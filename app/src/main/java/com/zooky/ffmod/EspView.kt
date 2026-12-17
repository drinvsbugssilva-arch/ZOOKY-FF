package com.zooky.ffmod

import android.content.Context
import android.graphics.*
import android.view.View

data class Alvo(
    var screenX: Float = 0f,
    var screenY: Float = 0f,
    var boxLeft: Float = 0f,
    var boxTop: Float = 0f,
    var boxRight: Float = 0f,
    var boxBottom: Float = 0f,
    var vida: Int = 100,
    var distancia: Float = 0f
)

class EspView(context: Context) : View(context) {

    var alvos: List<Alvo> = emptyList()
    var mostrarEsp: Boolean = true

    private val paintBox = Paint().apply {
        color = Color.parseColor("#AA82FF")
        style = Paint.Style.STROKE
        strokeWidth = 4f
        isAntiAlias = true
    }

    private val paintLinha = Paint().apply {
        color = Color.parseColor("#AA82FF")
        strokeWidth = 2f
        isAntiAlias = true
    }

    private val paintVida = Paint().apply {
        color = Color.parseColor("#50E678")
        style = Paint.Style.FILL
    }

    private val paintVidaFundo = Paint().apply {
        color = Color.parseColor("#55000000")
        style = Paint.Style.FILL
    }

    private val paintTexto = Paint().apply {
        color = Color.WHITE
        textSize = 30f
        isAntiAlias = true
        typeface = Typeface.DEFAULT_BOLD
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (!mostrarEsp) return

        val alturaTela = height.toFloat()
        val centroX = width / 2f

        for (alvo in alvos) {
            canvas.drawRect(alvo.boxLeft, alvo.boxTop, alvo.boxRight, alvo.boxBottom, paintBox)
            canvas.drawLine(centroX, alturaTela, alvo.screenX, alvo.boxTop, paintLinha)

            val alturaCaixa = alvo.boxBottom - alvo.boxTop
            val alturaVida = alturaCaixa * (alvo.vida.coerceIn(0, 100) / 100f)
            val bx = alvo.boxLeft - 10f
            canvas.drawRect(bx, alvo.boxTop, bx + 8f, alvo.boxBottom, paintVidaFundo)
            canvas.drawRect(bx, alvo.boxBottom - alturaVida, bx + 8f, alvo.boxBottom, paintVida)

            canvas.drawText(String.format("%.0fm", alvo.distancia),
                alvo.boxLeft, alvo.boxBottom + 34f, paintTexto)
        }
    }
}
