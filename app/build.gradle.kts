plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.example.scheduleapp"
    compileSdk {
        version = release(36)
    }

    defaultConfig {
        applicationId = "com.example.scheduleapp"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    // Базовый AndroidX и ViewModel
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    // Jetpack Compose (BOM задаёт согласованные версии UI-артефактов)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.bundles.compose.core)

    // Сеть (Retrofit + Kotlinx Serialization)
    implementation(libs.bundles.network.serialization)

    // Локальный кэш (Room + кодогенерация через KSP)
    implementation(libs.bundles.room)
    ksp(libs.room.compiler)

    // Тесты
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)

    // Инструменты отладки (только для debug-сборки)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

//    Настройки
    implementation(libs.androidx.datastore.preferences)
}
tasks.register("generateDocs") {
    group = "documentation"
    description = "Генерирует единый файл контрактов и Mermaid-граф"

    doLast {
        val srcDir = file("src/main/java") // или src/main/kotlin
        val basePackagePrefix = "com/example/scheduleapp/" // префикс, который убираем из путей
        val docsDir = rootProject.file("docs").apply { mkdirs() }
        val contractsFile = File(docsDir, "CONTRACTS.md")
        val graphFile = File(docsDir, "GRAPH.mmd")

        val md = StringBuilder("# Контракты и структура проекта\n\n")
        val mermaid = StringBuilder(
            """
            graph TD
                classDef ui fill:#e3f2fd,stroke:#1565c0,color:#0d47a1
                classDef domain fill:#e8f5e9,stroke:#2e7d32,color:#1b5e20
                classDef data fill:#fff3e0,stroke:#ef6c00,color:#e65100
                classDef core fill:#f3e5f5,stroke:#6a1b9a,color:#4a148c

            """.trimIndent() + "\n"
        )
        val knownTypes = mutableSetOf<String>()
        val dependencies = mutableListOf<Pair<String, String>>()

        val ktFiles = srcDir.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()

        // 1. Собираем все типы для графа
        val typeNameRegex = Regex("""\b(?:class|interface|object)\s+([A-Za-z0-9_]+)""")
        ktFiles.forEach { file ->
            typeNameRegex.findAll(file.readText()).forEach { knownTypes.add(it.groupValues[1]) }
        }

        data class MemberInfo(val signature: String, val doc: String, val isProperty: Boolean)
        data class TypeInfo(
            val header: String,
            val name: String,
            val fileRelPath: String,
            val essence: String?,
            val why: String?,
            val rawDoc: String?,
            val members: MutableList<MemberInfo> = mutableListOf()
        )

        val allParsedTypes = mutableListOf<TypeInfo>()

        val declRegex = Regex("""^((?:(?:public|internal|sealed|data|abstract|open|enum|value|annotation)\s+)*(?:class|interface|object))\s+([A-Za-z0-9_]+)""")
        val memberRegex = Regex("""^(?:(?:override|suspend|open|abstract|const|lateinit)\s+)*(fun|val|var)\s+(.+)""")

        ktFiles.forEach { file ->
            val lines = file.readLines()
            // Убираем com/example/scheduleapp/ из пути
            val relPath = file.relativeTo(srcDir).path
                .replace("\\", "/")
                .removePrefix(basePackagePrefix)

            var currentComment = mutableListOf<String>()
            var inComment = false
            var braceDepth = 0
            val typeStack = ArrayDeque<Pair<Int, TypeInfo>>()

            var i = 0
            while (i < lines.size) {
                val line = lines[i].trim()

                // Сбор KDoc /** ... */
                if (line.startsWith("/**")) {
                    currentComment.clear()
                    inComment = true
                    val singleLine = line.removePrefix("/**").removeSuffix("*/").trim()
                    if (singleLine.isNotEmpty()) currentComment.add(singleLine)
                    if (line.endsWith("*/")) inComment = false
                    i++
                    continue
                }
                if (inComment) {
                    if (line.endsWith("*/")) {
                        val cleaned = line.removeSuffix("*/").trim().removePrefix("*").trim()
                        if (cleaned.isNotEmpty()) currentComment.add(cleaned)
                        inComment = false
                    } else {
                        val cleaned = line.removePrefix("*").trim()
                        if (cleaned.isNotEmpty()) currentComment.add(cleaned)
                    }
                    i++
                    continue
                }

                if (line.isEmpty()) {
                    currentComment.clear()
                    i++
                    continue
                }

                // Объявление class / interface / object
                val declMatch = declRegex.find(line)
                if (declMatch != null && !line.startsWith("private ") && !line.startsWith("protected ")) {
                    val fullHeader = "${declMatch.groupValues[1]} ${declMatch.groupValues[2]}"
                    val typeName = declMatch.groupValues[2]

                    var essence: String? = null
                    var why: String? = null
                    val otherDoc = mutableListOf<String>()
                    // Словарь описаний полей из тегов @property / @param над классом
                    val propDocsFromHeader = mutableMapOf<String, String>()

                    currentComment.forEach { cLine ->
                        when {
                            cLine.startsWith("@essence") -> essence = cLine.removePrefix("@essence").trim()
                            cLine.startsWith("@why") -> why = cLine.removePrefix("@why").trim()
                            cLine.startsWith("@property") || cLine.startsWith("@param") -> {
                                val parts = cLine.substringAfter(" ").trim().split(Regex("""\s+"""), limit = 2)
                                if (parts.size == 2) propDocsFromHeader[parts[0]] = parts[1]
                            }
                            !cLine.startsWith("@") -> otherDoc.add(cLine)
                        }
                    }
                    currentComment.clear()

                    val typeInfo = TypeInfo(
                        header = fullHeader,
                        name = typeName,
                        fileRelPath = relPath,
                        essence = essence,
                        why = why,
                        rawDoc = otherDoc.joinToString(" ").ifEmpty { null }
                    )
                    allParsedTypes.add(typeInfo)

                    // Ищем наследование / реализацию интерфейсов после ':' (до '{')
                    val superPart = line.substringBefore("{")
                        .substringAfterLast(")", line.substringBefore("{"))
                    if (superPart.contains(":")) {
                        val parentsStr = superPart.substringAfter(":")
                        knownTypes.forEach { target ->
                            if (target != typeName && Regex("""\b$target\b""").containsMatchIn(parentsStr)) {
                                // Пунктирная стрелка для наследования / реализации
                                dependencies.add(typeName to "$target:::inherit")
                            }
                        }
                    }


                    // Собираем многострочный первичный конструктор с сохранением комментариев внутри (...)
                    val ctorLines = mutableListOf<String>()
                    var parenBalance = 0
                    var startedCtor = false
                    var headerBlock = line

                    if (line.contains('(')) {
                        startedCtor = true
                        parenBalance += line.count { it == '(' } - line.count { it == ')' }
                        ctorLines.add(line.substringAfter('('))
                    }

                    while (startedCtor && parenBalance > 0 && i + 1 < lines.size) {
                        i++
                        val nextLine = lines[i].trim()
                        headerBlock += " " + nextLine
                        parenBalance += nextLine.count { it == '(' } - nextLine.count { it == ')' }
                        ctorLines.add(nextLine)
                    }

                    // Разбираем параметры конструктора и их комментарии
                    if (startedCtor) {
                        var inlineDoc = ""
                        ctorLines.forEach { rawCtorLine ->
                            val l = rawCtorLine.trim()
                            when {
                                l.startsWith("//") -> inlineDoc = l.removePrefix("//").trim()
                                l.startsWith("/**") -> inlineDoc = l.removePrefix("/**").removeSuffix("*/").trim()
                                l.startsWith("*") && !l.startsWith("*/") -> {
                                    val part = l.removePrefix("*").trim()
                                    if (part.isNotEmpty()) inlineDoc = "$inlineDoc $part".trim()
                                }
                                l.startsWith("val ") || l.startsWith("var ") -> {
                                    // Проверяем комментарий в конце той же строки: val id: String, // ID урока
                                    val trailingComment = if (l.contains("//")) l.substringAfter("//").trim() else ""
                                    val codePart = l.substringBefore("//")
                                        .substringBefore("=")
                                        .trim()
                                        .removeSuffix(")")
                                        .removeSuffix("{")
                                        .trim()
                                        .removeSuffix(",")
                                        .trim()

                                    // Имя свойства: "val id: String" -> "id"
                                    val propName = codePart.removePrefix("val ").removePrefix("var ").substringBefore(":").trim()
                                    val finalDoc = trailingComment.ifEmpty { inlineDoc.ifEmpty { propDocsFromHeader[propName] ?: "" } }
                                    inlineDoc = ""

                                    typeInfo.members.add(MemberInfo(codePart, finalDoc, isProperty = true))

                                    knownTypes.forEach { target ->
                                        if (target != typeName && Regex("""\b$target\b""").containsMatchIn(codePart)) {
                                            dependencies.add(typeName to target)
                                        }
                                    }
                                }
                                l.startsWith("private ") -> inlineDoc = "" // Приватные поля пропускаем
                            }
                        }
                    }

                    val openBraces = headerBlock.count { it == '{' }
                    val closeBraces = headerBlock.count { it == '}' }
                    braceDepth += (openBraces - closeBraces)
                    if (openBraces > closeBraces) {
                        typeStack.addLast(braceDepth to typeInfo)
                    }

                    i++
                    continue
                }

                // Публичные свойства и методы внутри тела класса / интерфейса / объекта
                val activeType = typeStack.lastOrNull()
                if (activeType != null && braceDepth == activeType.first) {
                    val memberMatch = memberRegex.find(line)
                    if (memberMatch != null && !line.startsWith("private ") && !line.startsWith("protected ")) {
                        val kind = memberMatch.groupValues[1]
                        var sigBlock = line
                        while (sigBlock.count { it == '(' } > sigBlock.count { it == ')' } && i + 1 < lines.size) {
                            i++
                            sigBlock += " " + lines[i].trim()
                        }
                        val trailingComment = if (sigBlock.contains("//")) sigBlock.substringAfter("//").trim() else ""
                        val cleanSig = sigBlock
                            .substringBefore("//")
                            .substringBefore("{")
                            .substringBefore("=")
                            .replace(Regex("""\s+"""), " ")
                            .trim()
                        val docStr = currentComment.joinToString(" ").ifEmpty { trailingComment }
                        currentComment.clear()
                        activeType.second.members.add(
                            MemberInfo(
                                signature = cleanSig,
                                doc = docStr,
                                isProperty = (kind == "val" || kind == "var")
                            )
                        )
                        // Ищем использование наших типов в аргументах, возвращаемом типе или типе свойства
                        val ownerName = activeType.second.name
                        knownTypes.forEach { target ->
                            if (target != ownerName && Regex("""\b$target\b""").containsMatchIn(cleanSig)) {
                                dependencies.add(ownerName to target)
                            }
                        }

                        braceDepth += sigBlock.count { it == '{' } - sigBlock.count { it == '}' }
                        while (typeStack.isNotEmpty() && braceDepth < typeStack.last().first) {
                            typeStack.removeLast()
                        }
                        i++
                        continue
                    }
                }
                if (!line.startsWith("//")) {
                    braceDepth += line.count { it == '{' } - line.count { it == '}' }
                    while (typeStack.isNotEmpty() && braceDepth < typeStack.last().first) {
                        typeStack.removeLast()
                    }
                }
                if (!line.startsWith("@")) {
                    currentComment.clear()
                }
                i++
            }
        }
// 3. Генерация Markdown
        allParsedTypes.sortBy { it.name.lowercase() }

        allParsedTypes.forEach { t ->
            md.append("## `${t.name}`\n")
            md.append("- **Объявление:** `${t.header}`\n")
            md.append("- **Файл:** `${t.fileRelPath}`\n")
            if (t.essence != null) md.append("- **Суть:** ${t.essence}\n")
            if (t.why != null) md.append("- **Зачем:** ${t.why}\n")
            if (t.rawDoc != null && t.essence == null && t.why == null) {
                md.append("- **Описание:** ${t.rawDoc}\n")
            }
            val props = t.members.filter { it.isProperty }
            val funcs = t.members.filter { !it.isProperty }
            if (props.isNotEmpty()) {
                md.append("- **Поля и свойства:**\n")
                props.forEach { p ->
                    val desc = if (p.doc.isNotEmpty()) " — ${p.doc}" else ""
                    md.append("  - `${p.signature}`$desc\n")
                }
            }
            if (funcs.isNotEmpty()) {
                md.append("- **Функции**:\n")
                funcs.forEach { f ->
                    val desc = if (f.doc.isNotEmpty()) " — ${f.doc}" else ""
                    md.append("  - `${f.signature}`$desc\n")
                }
            }
            md.append("\n")
        }
        // Отрисовываем связи (обычные --> и наследование -.->)
        dependencies.distinct().forEach { (from, toRaw) ->
            if (toRaw.endsWith(":::inherit")) {
                val target = toRaw.removeSuffix(":::inherit")
                mermaid.append("    $from -.->$target\n")
            } else {
                mermaid.append("    $from --> $toRaw\n")
            }
        }

        mermaid.append("\n")

        // Раскрашиваем узлы в зависимости от папки, в которой лежит файл
        allParsedTypes.forEach { t ->
            val layerClass = when {
                t.fileRelPath.startsWith("ui/") -> "ui"
                t.fileRelPath.startsWith("domain/") -> "domain"
                t.fileRelPath.startsWith("data/") -> "data"
                t.fileRelPath.startsWith("core/") -> "core"
                else -> null
            }
            if (layerClass != null) {
                mermaid.append("    class ${t.name} $layerClass\n")
            }
        }

        contractsFile.writeText(md.toString())
        graphFile.writeText(mermaid.toString())

        println("Done! Assembled elements: ${allParsedTypes.size}, connetcions: ${dependencies.distinct().size}")
    }
}

tasks.named("preBuild") {
    dependsOn("generateDocs")
}
