package com.obinot.app.utils

/**
 * Audio compression math shared by every target (pure Kotlin, no Android deps).
 * The actual AAC/MediaCodec encoding lives behind
 * [com.obinot.app.platform.compressAudio].
 */
object AudioCompressor {

    /** Bitrate mínimo aceptable para voz. Por debajo de esto, preferimos avisar al usuario. */
    const val MIN_ACCEPTABLE_BITRATE = 48_000

    /** Bitrate ideal para voz: buena calidad, tamaño contenido. */
    const val IDEAL_VOICE_BITRATE = 96_000

    /** Bitrate máximo: no tiene sentido subir más para voz. */
    const val MAX_BITRATE = 128_000

    /** Tamaño objetivo por defecto (un poco por debajo de 25 MB para dar margen al protocolo HTTP). */
    const val DEFAULT_TARGET_SIZE_MB = 24.5

    private const val CONTAINER_OVERHEAD = 1.03   // cabeceras MP4/AAC

    /** Resultado del cálculo previo (puramente matemático, sin tocar el audio). */
    data class Estimate(
        /** true si vale la pena comprimir (el archivo pasa el objetivo y el bitrate actual es mayor que el necesario). */
        val worthCompressing: Boolean,
        /** true si, comprimiendo al mínimo aceptable, el archivo quedaría bajo `limitBytes`. */
        val canFitLimit: Boolean,
        /** Bitrate al que se comprimiría; null si no se puede cumplir el objetivo sin arruinar la voz. */
        val targetBitrate: Int?,
        /** Tamaño estimado tras comprimir (bytes), 0 si se desconoce la duración. */
        val estimatedBytes: Long,
        /** Tamaño mínimo posible (bytes) al bitrate mínimo aceptable. */
        val minPossibleBytes: Long
    )

    /**
     * Cálculo instantáneo: tamaño = duración × bitrate / 8. Permite decidir
     * ANTES de comprimir si el audio va a entrar en [limitBytes] (p. ej. el
     * máximo de Groq) y avisar al usuario de una vez si no.
     */
    fun estimate(
        durationMs: Long,
        originalBytes: Long,
        limitBytes: Long,
        targetSizeMB: Double
    ): Estimate {
        if (durationMs <= 0) {
            return Estimate(originalBytes > (targetSizeMB * 1024 * 1024).toLong(), true, IDEAL_VOICE_BITRATE, 0L, 0L)
        }
        val sec = durationMs / 1000.0
        val minBytes = (sec * MIN_ACCEPTABLE_BITRATE / 8.0 * CONTAINER_OVERHEAD).toLong()
        val target = calculateTargetBitrate(durationMs, targetSizeMB)
        val originalBitrate = originalBytes * 8.0 / sec
        val estimated = if (target != null) (sec * target / 8.0 * CONTAINER_OVERHEAD).toLong() else minBytes
        val overTarget = originalBytes > (targetSizeMB * 1024 * 1024).toLong()
        val reduces = target != null && originalBitrate > target * 1.08   // si ya está cerca, no gana nada
        return Estimate(
            worthCompressing = overTarget && reduces,
            canFitLimit = minBytes <= limitBytes,
            targetBitrate = target,
            estimatedBytes = estimated,
            minPossibleBytes = minBytes
        )
    }

    /**
     * Calcula el bitrate necesario para que el archivo entre en [targetSizeMB].
     * Retorna null si el bitrate requerido sería menor al mínimo aceptable.
     */
    fun calculateTargetBitrate(
        durationMs: Long,
        targetSizeMB: Double = DEFAULT_TARGET_SIZE_MB
    ): Int? {
        if (durationMs <= 0) return IDEAL_VOICE_BITRATE

        val durationSec = durationMs / 1000.0
        val targetBytes = targetSizeMB * 1024 * 1024
        val bitsPerSecond = (targetBytes * 8) / durationSec
        val bitrate = bitsPerSecond.toInt()

        return if (bitrate < MIN_ACCEPTABLE_BITRATE) null
        else bitrate.coerceAtMost(MAX_BITRATE)
    }
}
