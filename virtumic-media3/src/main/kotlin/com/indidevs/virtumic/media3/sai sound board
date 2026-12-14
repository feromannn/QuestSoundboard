
package com.indidevs.virtumic.media3

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.audio.ChannelMixingAudioProcessor
import androidx.media3.common.audio.ChannelMixingMatrix
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import java.nio.ByteBuffer

/**
 * Discards PCM audio when active, allowing the playback clock
 * to continue without outputting audio to physical speakers.
 */
@OptIn(UnstableApi::class)
class DiscardingAudioProcessor(
    private val shouldDiscardProvider: () -> Boolean
) : BaseAudioProcessor() {

    override fun isActive(): Boolean = shouldDiscardProvider()

    override fun onConfigure(
        inputAudioFormat: AudioProcessor.AudioFormat
    ): AudioProcessor.AudioFormat {
        val discard = shouldDiscardProvider()

        Log.d(
            "DiscardingProcessor",
            "Configured: active=$discard, format=$inputAudioFormat"
        )

        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        inputBuffer.position(inputBuffer.limit())
    }
}

/**
 * Dynamically configures channel mixing.
 */
@OptIn(UnstableApi::class)
class DynamicChannelMixingAudioProcessor(
    private val targetChannelCountProvider: () -> Int?,
    private val mixer: ChannelMixingAudioProcessor =
        ChannelMixingAudioProcessor()
) : AudioProcessor by mixer {

    override fun configure(
        inputAudioFormat: AudioProcessor.AudioFormat
    ): AudioProcessor.AudioFormat {

        val targetChannels =
            targetChannelCountProvider()
                ?: inputAudioFormat.channelCount

        val inputChannels = inputAudioFormat.channelCount

        val matrix = when {
            inputChannels == 1 && targetChannels == 1 -> {
                ChannelMixingMatrix(
                    1, 1, floatArrayOf(1.0f)
                )
            }

            inputChannels == 2 && targetChannels == 2 -> {
                ChannelMixingMatrix(
                    2, 2,
                    floatArrayOf(1.0f, 0.0f, 0.0f, 1.0f)
                )
            }

            inputChannels == 1 && targetChannels == 2 -> {
                ChannelMixingMatrix(
                    1, 2, floatArrayOf(1.0f, 1.0f)
                )
            }

            inputChannels == 2 && targetChannels == 1 -> {
                ChannelMixingMatrix(
                    2, 1, floatArrayOf(0.5f, 0.5f)
                )
            }

            else -> {
                ChannelMixingMatrix(
                    inputChannels,
                    targetChannels,
                    floatArrayOf(1.0f)
                )
            }
        }

        mixer.putChannelMixingMatrix(matrix)

        return mixer.configure(inputAudioFormat)
    }
}

/**
 * Dynamically updates SonicAudioProcessor output sample rate.
 */
@OptIn(UnstableApi::class)
class DynamicResamplingAudioProcessor(
    private val targetSampleRateProvider: () -> Int?,
    private val sonic: SonicAudioProcessor =
        SonicAudioProcessor()
) : AudioProcessor by sonic {

    override fun configure(
        inputAudioFormat: AudioProcessor.AudioFormat
    ): AudioProcessor.AudioFormat {

        val targetRate = targetSampleRateProvider()

        if (
            targetRate != null &&
            targetRate > 0 &&
            targetRate != inputAudioFormat.sampleRate
        ) {
            Log.i(
                "DynamicResampler",
                "Resampling: ${inputAudioFormat.sampleRate}Hz -> ${targetRate}Hz"
            )

            sonic.setOutputSampleRateHz(targetRate)

        } else {
            Log.d(
                "DynamicResampler",
                "Passthrough: ${inputAudioFormat.sampleRate}Hz"
            )

            sonic.setOutputSampleRateHz(
                androidx.media3.common.Format.NO_VALUE
            )
        }

        return sonic.configure(inputAudioFormat)
    }
}

/**
 * Custom RenderersFactory for virtual microphone audio injection.
 */
@OptIn(UnstableApi::class)
class AudioTrackRenderersFactory(
    context: Context,
    private val targetFormatProvider:
        () -> android.media.AudioFormat? = { null },
    private val shouldDiscardAudioProvider:
        () -> Boolean = { false },
    private val trackProvider: () -> AudioTrack?
) : DefaultRenderersFactory(context) {

    internal fun provideAudioTrack(): AudioTrack {
        return trackProvider()
            ?: throw IllegalStateException(
                "Failed to create virtual microphone injection AudioTrack. " +
                    "Local speaker fallback is prohibited."
            )
    }

    override fun buildAudioSink(
        context: Context,
        enableFloatOutput: Boolean,
        enableAudioTrackPlaybackParams: Boolean
    ): AudioSink {

        val discardingProcessor = DiscardingAudioProcessor(
            shouldDiscardProvider = shouldDiscardAudioProvider
        )

        val channelMixer = DynamicChannelMixingAudioProcessor(
            targetChannelCountProvider = {
                targetFormatProvider()?.channelCount
            }
        )

        val dynamicResampler = DynamicResamplingAudioProcessor(
            targetSampleRateProvider = {
                targetFormatProvider()?.sampleRate
            }
        )

        // Media3 1.5.1 AudioTrackProvider uses three parameters.
        val customProvider =
            DefaultAudioSink.AudioTrackProvider {
                audioTrackConfig,
                media3AudioAttributes,
                audioSessionId ->

                if (shouldDiscardAudioProvider()) {

                    createSilentClockTrack(
                        audioTrackConfig,
                      media3AudioAttributes.audioAttributesV21.audioAttributes,
                        audioSessionId
                    )

                } else {
                    provideAudioTrack()
                }
            }

        return DefaultAudioSink.Builder(context)
            .setAudioTrackProvider(customProvider)
            .setAudioProcessors(
                arrayOf(
                    discardingProcessor,
                    channelMixer,
                    dynamicResampler
                )
            )
            .build()
    }

    /**
     * Creates a silent AudioTrack for App capture clock.
     */
    private fun createSilentClockTrack(
        audioTrackConfig: AudioSink.AudioTrackConfig,
        audioAttributes: AudioAttributes,
        audioSessionId: Int
    ): AudioTrack {

        val audioFormat = AudioFormat.Builder()
            .setSampleRate(audioTrackConfig.sampleRate)
            .setChannelMask(audioTrackConfig.channelConfig)
            .setEncoding(audioTrackConfig.encoding)
            .build()

        val builder = AudioTrack.Builder()
            .setAudioAttributes(audioAttributes)
            .setAudioFormat(audioFormat)
            .setBufferSizeInBytes(
                audioTrackConfig.bufferSize.coerceAtLeast(1)
            )
            .setTransferMode(AudioTrack.MODE_STREAM)

        if (audioSessionId > 0) {
            builder.setSessionId(audioSessionId)
        }

        val track = builder.build()

        if (track.state != AudioTrack.STATE_INITIALIZED) {
            track.release()

            throw IllegalStateException(
                "Failed to create ExoPlayer silent clock AudioTrack"
            )
        }

        return track
    }
}
