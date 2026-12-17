package com.zooky.ffmod

object Native {
    init {
        System.loadLibrary("zooky")
    }

    external fun acharPid(pacote: String): Int
    external fun acharBaseLib(pid: Int, nomeLib: String): Long
    external fun lerFloat(pid: Int, endereco: Long): Float
    external fun lerInt(pid: Int, endereco: Long): Int
}
