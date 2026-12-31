package com.pocketlinux

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack

class AudioBridge {
    private var track: AudioTrack? = null

    @Synchronized
    fun start(sampleRate: Int = 48000, channels: Int = 2): Boolean {
        stop()

        val channelMask = if (channels == 1) {
            AudioFormat.CHANNEL_OUT_MONO
        } else {
            AudioFormat.CHANNEL_OUT_STEREO
        }

        val minimum = AudioTrack.getMinBufferSize(
            sampleRate,
            channelMask,
            AudioFormat.ENCODING_PCM_16BIT
        )

        if (minimum <= 0) return false

        return runCatching {
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(
                            AudioAttributes.CONTENT_TYPE_SONIFICATION
                        )
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(sampleRate)
                        .setChannelMask(channelMask)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .build()
                )
                .setBufferSizeInBytes(minimum * 4)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            track?.play()
            true
        }.getOrDefault(false)
    }

    fun writePcm16(data: ShortArray): Int {
        return track?.write(
            data,
            0,
            data.size,
            AudioTrack.WRITE_BLOCKING
        ) ?: -1
    }

    @Synchronized
    fun stop() {
        runCatching {
            track?.pause()
            track?.flush()
            track?.release()
        }
        track = null
    }
}
