package com.narotech.minmanage

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.VideoFrameDecoder
import com.narotech.minmanage.updater.UpdateCheckWorker

class MinManageApp : Application(), ImageLoaderFactory {
    override fun onCreate() {
        super.onCreate()
        UpdateCheckWorker.createChannels(this)
        UpdateCheckWorker.schedulePeriodicCheck(this)
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .components {
                add(VideoFrameDecoder.Factory())
            }
            .crossfade(true)
            .build()
    }
}
