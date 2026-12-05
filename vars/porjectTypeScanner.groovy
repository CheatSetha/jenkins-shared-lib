package org.cheatsetha.jenkins

/** Detects React/Node package tooling and Spring Boot build tooling in a Jenkins workspace. */
class ProjectTypScanner implements Serializable {
    private final def steps

    ProjectTypScanner(def steps) {
        this.steps = steps
    }

    Map call(String rootDir = '.') {
        String root = rootDir?.trim() ? rootDir.trim().replaceAll('/+$', '') : '.'
        List<Map> components = []

        String packageJsonPath = path(root, 'package.json')
        if (steps.fileExists(packageJsonPath)) {
            String packageJson = steps.readFile(file: packageJsonPath)
            if (hasReactDependency(packageJson)) {
                String packageManager = detectPackageManager(root, packageJson)
                components << [
                    projectType: 'react',
                    framework: 'React',
                    runtime: 'Node.js',
                    runtimeVersion: detectNodeVersion(root, packageJson),
                    buildTool: packageManager,
                    executable: packageManager,
                    manifest: packageJsonPath
                ]
            }
        }

        String pomPath = path(root, 'pom.xml')
        if (steps.fileExists(pomPath)) {
            String pom = steps.readFile(file: pomPath)
            if (isSpringBootMaven(pom)) {
                components << springComponent(root, 'maven', pomPath)
            }
        }

        ['build.gradle', 'build.gradle.kts'].each { gradleFile ->
            String gradlePath = path(root, gradleFile)
            if (steps.fileExists(gradlePath)) {
                String gradle = steps.readFile(file: gradlePath)
                if (isSpringBootGradle(gradle)) {
                    components << springComponent(root, 'gradle', gradlePath)
                }
            }
        }

        if (components.isEmpty()) {
            return [projectType: 'unknown', frameworks: [], buildTool: null, components: []]
        }

        List<String> frameworks = components.collect { it.framework }.unique()
        List<String> buildTools = components.collect { it.buildTool }.unique()

        return [
            projectType: frameworks.size() > 1 ? 'multi' : components[0].projectType,
            frameworks: frameworks,
            buildTool: buildTools.size() == 1 ? buildTools[0] : buildTools,
            components: components
        ]
    }

    private Map springComponent(String root, String buildTool, String manifest) {
        String wrapperName = buildTool == 'maven' ? 'mvnw' : 'gradlew'
        String executable = steps.fileExists(path(root, wrapperName))
            ? path(root, wrapperName)
            : buildTool

        return [
            projectType: 'spring-boot',
            framework: 'Spring Boot',
            runtime: 'Java',
            buildTool: buildTool,
            executable: executable,
            manifest: manifest
        ]
    }

    private String detectPackageManager(String root, String packageJson) {
        def declared = packageJson =~ /(?m)["']packageManager["']\s*:\s*["'](npm|yarn|pnpm|bun)(?:@[^"']*)?["']/
        if (declared.find()) return declared.group(1)

        Map<String, String> lockFiles = [
            'package-lock.json': 'npm',
            'npm-shrinkwrap.json': 'npm',
            'yarn.lock': 'yarn',
            'pnpm-lock.yaml': 'pnpm',
            'bun.lock': 'bun',
            'bun.lockb': 'bun'
        ]
        List<String> found = lockFiles.findAll { fileName, manager ->
            steps.fileExists(path(root, fileName))
        }.values().toList().unique()

        if (found.size() > 1) return 'ambiguous'
        return found ? found[0] : 'npm'
    }

    private String detectNodeVersion(String root, String packageJson) {
        String nvmrc = path(root, '.nvmrc')
        if (steps.fileExists(nvmrc)) {
            return steps.readFile(file: nvmrc).trim()
        }

        def engines = packageJson =~ /(?s)["']engines["']\s*:\s*\{[^}]*["']node["']\s*:\s*["']([^"']+)["']/
        return engines.find() ? engines.group(1) : 'unspecified'
    }

    private boolean hasReactDependency(String packageJson) {
        (packageJson =~ /(?m)["']react["']\s*:/).find()
    }

    private boolean isSpringBootMaven(String pom) {
        (pom =~ /(?is)<artifactId>spring-boot-starter-parent<\/artifactId>/).find() ||
            (pom =~ /(?is)<artifactId>spring-boot-maven-plugin<\/artifactId>/).find() ||
            (pom =~ /(?is)<artifactId>spring-boot-starter(?:-[^<]+)?<\/artifactId>/).find()
    }

    private boolean isSpringBootGradle(String gradle) {
        (gradle =~ /(?is)org\.springframework\.boot/).find() ||
            (gradle =~ /(?is)spring-boot-starter(?:-[A-Za-z0-9-]+)?/).find()
    }

    private String path(String root, String file) {
        root == '.' ? file : "${root}/${file}"
    }
}
