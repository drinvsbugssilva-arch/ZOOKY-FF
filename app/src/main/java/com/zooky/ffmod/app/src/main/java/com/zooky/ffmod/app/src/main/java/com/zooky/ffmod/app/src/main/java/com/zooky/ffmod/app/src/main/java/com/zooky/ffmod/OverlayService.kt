package com.zooky.ffmod

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.*
import kotlin.concurrent.thread
import kotlin.math.sqrt

class OverlayService : Service() {

    private lateinit var wm: WindowManager
    private lateinit var espView: EspView
    private lateinit var painelView: LinearLayout

    @Volatile private var rodando = true
    private var pidFF = -1
    private var baseLib = 0L
    private var baseMatriz = 0L
    private var baseLista = 0L

    private var aimbotAtivo = false
    private var espAtivo = true
    private var alvoTipo = "Pescoço"
    private val fov = 300f
    private val suavidade = 0.3f
    private val distMax = 300f

    // ==== COLOQUE OS OFFSETS DA VERSÃO 1.135.1 AQUI ====
    private val OFF_MATRIZ = 0x0L
    private val OFF_LISTA  = 0x0L
    private val OFF_POS    = 0x0L
    private val OFF_VIDA   = 0x0L
    // ===================================================

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager

        espView = EspView(this)
        val paramsEsp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
        wm.addView(espView, paramsEsp)

        painelView = construirPainel()
        val paramsPainel = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 40
            y = 120
        }
        wm.addView(painelView, paramsPainel)

        iniciarForeground()
        iniciarLoop()
    }

    private fun iniciarForeground() {
        val canal = "zooky"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(
                NotificationChannel(canal, "Zooky", NotificationManager.IMPORTANCE_LOW)
            )
            val notif = Notification.Builder(this, canal)
                .setContentTitle("Zooky Mod Menu")
                .setContentText("Rodando em segundo plano")
                .setSmallIcon(android.R.drawable.ic_menu_info_details)
                .build()
            startForeground(1, notif)
        }
    }

    private fun construirPainel(): LinearLayout {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xCC14141C.toInt())
            setPadding(24, 24, 24, 24)
        }

        box.addView(TextView(this).apply {
            text = "Zooky Mod Menu"
            setTextColor(0xFFAA82FF.toInt())
            textSize = 16f
        })

        fun toggle(label: String, get: () -> Boolean, set: (Boolean) -> Unit) {
            val btn = Button(this)
            btn.text = "$label: ${if (get()) "ON" else "OFF"}"
            btn.setOnClickListener {
                set(!get())
                btn.text = "$label: ${if (get()) "ON" else "OFF"}"
            }
            box.addView(btn)
        }

        toggle("Aimbot", { aimbotAtivo }, { aimbotAtivo = it })
        toggle("ESP", { espAtivo }, { espAtivo = it; espView.mostrarEsp = it })

        val btnAlvo = Button(this).apply {
            text = "Alvo: $alvoTipo"
            setOnClickListener {
                alvoTipo = when (alvoTipo) {
                    "Cabeça" -> "Pescoço"
                    "Pescoço" -> "Peito"
                    else -> "Cabeça"
                }
                text = "Alvo: $alvoTipo"
            }
        }
        box.addView(btnAlvo)

        box.addView(Button(this).apply {
            text = "Fechar"
            setOnClickListener { stopSelf() }
        })

        var x0 = 0; var y0 = 0; var px = 0; var py = 0
        box.setOnTouchListener { _, ev ->
            val lp = box.layoutParams as WindowManager.LayoutParams
            when (ev.action) {
                MotionEvent.ACTION_DOWN -> {
                    x0 = lp.x; y0 = lp.y
                    px = ev.rawX.toInt(); py = ev.rawY.toInt()
                }
                MotionEvent.ACTION_MOVE -> {
                    lp.x = x0 + (ev.rawX.toInt() - px)
                    lp.y = y0 + (ev.rawY.toInt() - py)
                    wm.updateViewLayout(box, lp)
                }
            }
            true
        }
        return box
    }

    private fun iniciarLoop() {
        thread(name = "zooky-loop") {
            while (rodando) {
                pidFF = Native.acharPid("com.dts.freefireth")
                if (pidFF > 0) break
                Thread.sleep(500)
            }
            if (pidFF <= 0) { rodando = false; return@thread }

            baseLib = Native.acharBaseLib(pidFF, "libil2cpp.so")
            baseMatriz = baseLib + OFF_MATRIZ
            baseLista = baseLib + OFF_LISTA

            while (rodando) {
                try {
                    val largura = espView.width
                    val altura = espView.height
                    if (largura <= 0 || altura <= 0) { Thread.sleep(100); continue }

                    val matriz = lerMatriz()
                    val inimigos = acharInimigos()

                    val alvosScreen = ArrayList<Alvo>()
                    var melhorAlvo: Alvo? = null
                    var melhorDistCentro = Float.MAX_VALUE
                    val centroX = largura / 2f
                    val centroY = altura / 2f

                    for (ini in inimigos) {
                        val alt = when (alvoTipo) {
                            "Cabeça" -> 1.55f
                            "Pescoço" -> 1.35f
                            else -> 1.1f
                        }
                        val p = projetar(matriz, ini.x, ini.y + alt, ini.z, largura.toFloat(), altura.toFloat())
                        if (!p.third || p.first == null || p.second == null) continue

                        val pTop = projetar(matriz, ini.x, ini.y + 1.75f, ini.z, largura.toFloat(), altura.toFloat())
                        val pBot = projetar(matriz, ini.x, ini.y, ini.z, largura.toFloat(), altura.toFloat())

                        val alvo = Alvo(
                            screenX = p.first!!, screenY = p.second!!,
                            boxLeft = p.first!! - 60f, boxRight = p.first!! + 60f,
                            boxTop = pTop.first ?: p.second!!, boxBottom = pBot.second ?: p.second!!,
                            vida = ini.vida, distancia = ini.dist
                        )
                        alvosScreen.add(alvo)

                        val dCentro = sqrt((alvo.screenX - centroX) * (alvo.screenX - centroX) +
                                (alvo.screenY - centroY) * (alvo.screenY - centroY))
                        if (dCentro <= fov && dCentro < melhorDistCentro) {
                            melhorDistCentro = dCentro
                            melhorAlvo = alvo
                        }
                    }

                    espView.alvos = alvosScreen
                    espView.postInvalidate()

                    if (aimbotAtivo && melhorAlvo != null) {
                        val dx = (melhorAlvo.screenX - centroX) * suavidade
                        val dy = (melhorAlvo.screenY - centroY) * suavidade
                        AimbotService.instancia?.arrastar(dx, dy)
                    }

                    Thread.sleep(16)
                } catch (e: Exception) {
                    Thread.sleep(100)
                }
            }
        }
    }

    private fun lerMatriz(): FloatArray {
        val m = FloatArray(16)
        for (i in 0 until 16) m[i] = Native.lerFloat(pidFF, baseMatriz + i * 4L)
        return m
    }

    private fun acharInimigos(): List<Inimigo> {
        val lista = ArrayList<Inimigo>()
        for (i in 0 until 50) {
            val base = baseLista + i * 8L
            val vida = if (OFF_VIDA != 0L) Native.lerInt(pidFF, base + OFF_VIDA) else 100
            if (vida <= 0 || vida > 200) continue

            val x = Native.lerFloat(pidFF, base + OFF_POS)
            val y = Native.lerFloat(pidFF, base + OFF_POS + 4L)
            val z = Native.lerFloat(pidFF, base + OFF_POS + 8L)
            if (x == 0f && y == 0f && z == 0f) continue

            val d = sqrt(x * x + y * y + z * z)
            if (d in 0.5f..distMax) lista.add(Inimigo(x, y, z, vida, d))
        }
        return lista
    }

    private fun projetar(m: FloatArray, x: Float, y: Float, z: Float, larg: Float, alt: Float): Triple<Float?, Float?, Boolean> {
        val cx = x * m[0] + y * m[4] + z * m[8] + m[12]
        val cy = x * m[1] + y * m[5] + z * m[9] + m[13]
        val cw = x * m[2] + y * m[6] + z * m[10] + m[14]
        if (cw <= 0.001f) return Triple(null, null, false)
        val ndcX = cx / cw
        val ndcY = cy / cw
        return Triple((ndcX + 1f) * 0.5f * larg, (1f - ndcY) * 0.5f * alt, true)
    }

    data class Inimigo(val x: Float, val y: Float, val z: Float, val vida: Int, val dist: Float)

    override fun onDestroy() {
        super.onDestroy()
        rodando = false
        try { wm.removeView(espView) } catch (_: Exception) {}
        try { wm.removeView(painelView) } catch (_: Exception) {}
    }
}
