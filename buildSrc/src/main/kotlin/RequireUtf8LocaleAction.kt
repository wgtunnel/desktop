import java.io.Serializable
import org.gradle.api.Action
import org.gradle.api.GradleException
import org.gradle.api.Task

/**
 * On Linux, native-image fixes the file name encoding (sun.jnu.encoding) from the build's locale.
 * Built without a UTF-8 locale, the app can't open paths with non-ASCII characters, whatever the
 * user's locale.
 */
class RequireUtf8LocaleAction : Action<Task>, Serializable {
    override fun execute(task: Task) {
        if (!System.getProperty("os.name").orEmpty().lowercase().startsWith("linux")) return
        val locale =
            listOf("LC_ALL", "LC_CTYPE", "LANG").firstNotNullOfOrNull { name ->
                System.getenv(name)?.takeIf { it.isNotBlank() }
            }
        val utf8 =
            locale != null && Regex("utf-?8", RegexOption.IGNORE_CASE).containsMatchIn(locale)
        if (!utf8) {
            throw GradleException(
                "${task.path} needs a UTF-8 locale, but the locale is '${locale ?: "unset"}'. " +
                    "Set LC_ALL=C.UTF-8, or the app won't open files with non-ASCII paths.",
            )
        }
    }
}
