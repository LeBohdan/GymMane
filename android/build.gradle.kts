allprojects {
    repositories {
        google()
        mavenCentral()
    }
}

val newBuildDir: Directory =
    rootProject.layout.buildDirectory
        .dir("../../build")
        .get()
rootProject.layout.buildDirectory.value(newBuildDir)

subprojects {
    val newSubprojectBuildDir: Directory = newBuildDir.dir(project.name)
    project.layout.buildDirectory.value(newSubprojectBuildDir)
}
subprojects {
    project.evaluationDependsOn(":app")
}

// Some Flutter plugins (e.g. file_picker, home_widget) are still compiled
// against an older compileSdk, while the flutter_plugin_android_lifecycle
// dependency of the bundled Flutter engine requires compileSdk >= 36.
// Raise every Android module's compileSdk to 36 so the AAR metadata check passes.
subprojects {
    val target = this
    fun raiseCompileSdk() {
        val androidExt = target.extensions.findByName("android") ?: return
        val getter = androidExt.javaClass.methods.firstOrNull {
            it.name == "getCompileSdkVersion" && it.parameterCount == 0
        } ?: return
        val setter = androidExt.javaClass.methods.firstOrNull {
            it.name == "setCompileSdkVersion" && it.parameterCount == 1 &&
                (it.parameterTypes[0] == java.lang.Integer.TYPE ||
                    it.parameterTypes[0] == java.lang.Integer::class.java)
        } ?: return
        val raw = getter.invoke(androidExt)
        val current = when (raw) {
            is Number -> raw.toInt()
            is String -> raw.removePrefix("android-").toIntOrNull() ?: 0
            else -> 0
        }
        if (current < 36) {
            setter.invoke(androidExt, 36)
        }
    }
    if (target.state.executed) {
        raiseCompileSdk()
    } else {
        target.afterEvaluate { raiseCompileSdk() }
    }
}

tasks.register<Delete>("clean") {
    delete(rootProject.layout.buildDirectory)
}
