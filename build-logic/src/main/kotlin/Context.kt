import dev.kikugie.stonecutter.build.StonecutterBuildExtension
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import me.modmuss50.mpp.platforms.modrinth.ModrinthEnvironment
import org.gradle.api.JavaVersion
import org.gradle.api.Project

class Context(
	val project: Project,
	val extension: ModPlatformExtension,
	val loader: Loader,
	val stonecutter: StonecutterBuildExtension
) {
	private fun require(key: String): String =
		runCatching { project.sc.properties.getAs<String>(key) }.getOrNull()?.takeIf { it.isNotBlank() }
			?: error("Missing required property '$key' in stonecutter.properties.toml")

	private fun optional(key: String, fallback: String = ""): String =
		runCatching { project.sc.properties.getAs<String>(key) }.getOrNull()?.takeIf { it.isNotBlank() } ?: fallback

	val currentMcVersion: String by lazy {
		stonecutter.current.version
	}

	val modId: String by lazy { require("mod.id") }
	val modName: String by lazy { require("mod.name") }
	val modGroup: String by lazy { require("mod.group") }
	val modVersion: String by lazy { require("mod.version") }
	val channelTag: String by lazy { optional("mod.channel_tag") }
	val description: String by lazy { optional("mod.description") }
	val licenseName: String by lazy { require("mod.license.name") }
	val licenseUrl: String by lazy { require("mod.license.url") }
	val licenseDist: String by lazy { optional("mod.license.dist", "repo") }
	val inceptionYear: String by lazy { optional("mod.inception_year") }
	// [LogFilter 迁移] 图标路径可配置: fabric.mod.json 的 icon 与 neoforge.mods.toml 的 logoFile/iconFile 共用
	val icon: String by lazy { optional("mod.icon", "assets/icon.png") }

	// [2026-12-25 pack.mcmeta 修复] 资源包格式号: 读全局 [pack_format] 表 (stonecutter.properties.toml) 里以本节点 MC 版本为键的那一条
	// [长期记忆: 023] Stonecutter 机制 (探针实证): 属性被拍平成 "pack_format:1.18.2" 这类冒号分隔的键, 查找时按标签 (loader, 版本) 剥段,
	// 所以在 1.18.2 节点上 rawOrNull("pack_format") 直接返回该版本的原始值, 三 loader 共用一条, 无需取整表再手动按版本号索引
	// [长期记忆: 013] 正式 jar 缺 pack.mcmeta 的根因与修复背景
	val packFormat: Int by lazy {
		val element = project.sc.properties.rawOrNull("pack_format")
			?: error("Missing '[pack_format]' table in stonecutter.properties.toml")
		// 本节点版本没登记时剥标签落空, Stonecutter 退回整表 (SCMap), 借此把已登记版本列进报错
		element.asMapOrNull()?.let {
			error("No pack_format entry for Minecraft $currentMcVersion in stonecutter.properties.toml '[pack_format]' table; registered versions: ${it.keys}")
		}
		element.asPrimitiveOrNull()?.toIntOrNull()
			?: error("Invalid pack_format for Minecraft $currentMcVersion in stonecutter.properties.toml: $element (expected an integer)")
	}

	// [2026-12-25 pack.mcmeta 修复] pack.mcmeta 正文, 由 ModPlatformPlugin 的 generatePackMetadata 任务写盘:
	// 替代模板遗留的源文件 (其 description 的 ${mod_id} 无人展开, pack_format 硬编码 15 仅对 1.20.1 正确)
	val packMetadata: String by lazy {
		JSON.encodeToString(
			JsonObject.serializer(),
			buildJsonObject {
				putJsonObject("pack") {
					put("pack_format", packFormat)
					put("description", "$modName resources")
				}
			}
		)
	}

	val environment: ModrinthEnvironment by lazy {
		val env = require("mod.environment")
		runCatching { ModrinthEnvironment.valueOf(env.uppercase()) }.getOrElse {
			val entries = ModrinthEnvironment.entries.joinToString { it.name.lowercase() }
			error("""
				Invalid mod.environment '$env' in stonecutter.properties.toml.
				Valid values: $entries
				See https://github.com/modmuss50/mod-publish-plugin/blob/main/src/main/kotlin/me/modmuss50/mpp/platforms/modrinth/ModrinthEnvironment.kt for documentation.
			""".trimIndent()
			)
		}
	}
	val environmentPhysicalClient: Boolean by lazy {
		when (environment) {
			ModrinthEnvironment.DEDICATED_SERVER_ONLY -> false

			ModrinthEnvironment.CLIENT_ONLY,
			ModrinthEnvironment.SERVER_ONLY,
			ModrinthEnvironment.CLIENT_AND_SERVER,
			ModrinthEnvironment.SERVER_ONLY_CLIENT_OPTIONAL,
			ModrinthEnvironment.CLIENT_ONLY_SERVER_OPTIONAL,
			ModrinthEnvironment.CLIENT_OR_SERVER_PREFERS_BOTH,
			ModrinthEnvironment.CLIENT_OR_SERVER,
			ModrinthEnvironment.SINGLEPLAYER_ONLY -> true
		}
	}
	val environmentPhysicalServer: Boolean by lazy {
		when (environment) {
			ModrinthEnvironment.CLIENT_ONLY,
			ModrinthEnvironment.SINGLEPLAYER_ONLY -> false

			ModrinthEnvironment.SERVER_ONLY,
			ModrinthEnvironment.DEDICATED_SERVER_ONLY,
			ModrinthEnvironment.CLIENT_AND_SERVER,
			ModrinthEnvironment.SERVER_ONLY_CLIENT_OPTIONAL,
			ModrinthEnvironment.CLIENT_ONLY_SERVER_OPTIONAL,
			ModrinthEnvironment.CLIENT_OR_SERVER_PREFERS_BOTH,
			ModrinthEnvironment.CLIENT_OR_SERVER -> true
		}
	}

	val authors: List<String> by lazy {
		runCatching {
			project.sc.properties.raw("mod.authors").asList().map { it.toString() }
		}.getOrElse { error("Missing or malformed 'mod.authors' in stonecutter.properties.toml") }
	}

	val contributors: List<String> by lazy {
		runCatching {
			project.sc.properties.raw("mod.contributors").asList().map { it.toString() }
		}.getOrElse { emptyList() }
	}

	val sourcesUrl: String by lazy { require("mod.sources_url") }
	val homepageUrl: String by lazy { require("mod.homepage_url") }
	val discordUrl: String by lazy { optional("mod.discord_url") }
	val issuesUrl: String by lazy { optional("mod.issues_url", "$sourcesUrl/issues") }

	val isSnapshot: Boolean by lazy { !project.envTrue("MOD_IS_RELEASE") }
	val baseVersion: String by lazy { "$modVersion$channelTag" }
	val snapshotSuffix: String by lazy { if (isSnapshot) "-SNAPSHOT" else "" }
	val fullVersion: String by lazy { "$baseVersion-${loader.id}+$currentMcVersion$snapshotSuffix" }
	val basicVersion: String by lazy { "$baseVersion$snapshotSuffix" }

	val publishAdditionalVersions: List<String> by lazy {
		project.sc.properties.rawOrNull("publish.additionalVersions")?.to<List<String>>().orEmpty()
	}

	val javaVersion: JavaVersion by lazy {
		when {
			stonecutter.eval(currentMcVersion, ">=26") -> JavaVersion.VERSION_25
			stonecutter.eval(currentMcVersion, ">=1.20.5") -> JavaVersion.VERSION_21
			stonecutter.eval(currentMcVersion, ">=1.18") -> JavaVersion.VERSION_17
			stonecutter.eval(currentMcVersion, ">=1.17") -> JavaVersion.VERSION_16
			else -> JavaVersion.VERSION_1_8
		}
	}
}
