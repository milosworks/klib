package xyz.milosworks.klib.resourcepacks

import com.mojang.logging.LogUtils
import kotlinx.serialization.KSerializer
import kotlinx.serialization.StringFormat
import net.minecraft.resources.FileToIdConverter
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.packs.resources.ResourceManager
import net.minecraft.server.packs.resources.SimplePreparableReloadListener
import net.minecraft.util.profiling.ProfilerFiller
import org.slf4j.Logger
import java.io.InputStreamReader

/**
 * Loads the files of a folder, from every resource pack or data pack, and turns each one into a [T] with
 * kotlinx.serialization. The id of a file comes from its path. With `my_data` as [directory],
 * `assets/mymod/my_data/tools/axe.json` is `mymod:tools/axe`. If a file has an error, it is logged and skipped.
 *
 * Extend it, and use what was loaded in [apply], which is called each time the packs are reloaded. Then register it
 * with the `ReloadListenerRegistry` of Architectury, with `PackType.CLIENT_RESOURCES` for resource packs (only on the
 * client) or `PackType.SERVER_DATA` for data packs.
 *
 * ### Example
 * ```kotlin
 * class MyDataListener : SerializationReloadListener<MyData>(
 *     format = Json { ignoreUnknownKeys = true },
 *     serializer = MyData.serializer(),
 *     directory = "my_data",
 *     fileExtension = ".json",
 * ) {
 *     override fun apply(
 *         prepared: Map<ResourceLocation, MyData>,
 *         resourceManager: ResourceManager,
 *         profiler: ProfilerFiller,
 *     ) {
 *         MyDataRegistry.ENTRIES.clear()
 *         MyDataRegistry.ENTRIES += prepared
 *     }
 * }
 * ```
 *
 * @param format What the files are written in, like `Json` or `Toml`.
 * @param directory The folder inside the namespace. Its subfolders are loaded too.
 * @param fileExtension How the name of the files ends, with the dot, like `.json`.
 */
abstract class SerializationReloadListener<T>(
    private val format: StringFormat,
    private val serializer: KSerializer<T>,
    private val directory: String,
    private val fileExtension: String,
) : SimplePreparableReloadListener<Map<ResourceLocation, T>>() {

    companion object {
        private val LOGGER: Logger = LogUtils.getLogger()
    }

    /**
     * Returns whether a file is loaded. Override it if the folder also has files that are something else.
     *
     * @param fileLocation The whole path, with the folder and the extension, like `mymod:my_data/tools/axe.json`.
     */
    protected open fun shouldLoadResource(fileLocation: ResourceLocation): Boolean = true

    /**
     * Reads the files, before [apply] and in another thread. If several packs have the same file, only the one of the
     * pack with the highest priority is read.
     */
    override fun prepare(
        resourceManager: ResourceManager,
        profiler: ProfilerFiller,
    ): Map<ResourceLocation, T> {
        val dataMap = mutableMapOf<ResourceLocation, T>()
        val fileToIdConverter = FileToIdConverter(directory, fileExtension)

        for ((fileLocation, resource) in fileToIdConverter.listMatchingResources(resourceManager)) {
            if (!shouldLoadResource(fileLocation)) continue
            val resourceId = fileToIdConverter.fileToId(fileLocation)
            try {
                InputStreamReader(resource.open()).use { reader ->
                    dataMap[resourceId] = format.decodeFromString(serializer, reader.readText())
                }
            } catch (e: Exception) {
                LOGGER.error("Couldn't parse data file {} from {}", resourceId, fileLocation, e)
            }
        }
        return dataMap
    }
}
