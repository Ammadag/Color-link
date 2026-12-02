package com.example.colorlink.data.assets

import com.example.colorlink.data.resources.Res
import org.jetbrains.compose.resources.ExperimentalResourceApi

/** Reads a bundled level pack JSON. Interface so tests can supply JSON without resources. */
interface LevelAssetReader {
    suspend fun readPack(packId: String): String
}

internal class ComposeResourcesLevelAssetReader : LevelAssetReader {
    @OptIn(ExperimentalResourceApi::class)
    override suspend fun readPack(packId: String): String =
        Res.readBytes("files/levels/$packId.json").decodeToString()
}
