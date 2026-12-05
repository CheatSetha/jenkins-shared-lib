/**
 * Jenkins shared-library global step.
 * File name is intentionally `porjectTypeScanner.groovy` to match the existing
 * shared-lib repository spelling; call it as porjectTypeScanner('.').
 */
def call(String rootDir = '.') {
    String root = rootDir?.trim() ? rootDir.trim().replaceAll('/+$', '') : '.'
    List<Map> components = []

    String packageJsonPath = projectPath(root, 'package.json')
    if (fileExists(packageJsonPath)) {
        String packageJson = readFile(file: packageJsonPath)
        if (hasReactDependency(packageJson)) {
            String manager = detectPackageManager(root)
            components << [
                projectType: 'react',
                framework: 'React',
                runtime: 'Node.js',
                runtimeVersion: detectNodeVersion(root, packageJson),
                buildTool: manager,
                executable: manager,
                manifest: packageJsonPath
            ]
        }
    }

    String pomPath = projectPath(root, 'pom.xml')
    if (fileExists(pomPath)) {
        String pom = readFile(file: pomPath)
        if (isSpringBootMaven(pom)) {
            components << springComponent(root, 'maven', pomPath)
        }
    }

    ['build.gradle', 'build.gradle.kts'].each { gradleFile ->
        String gradlePath = projectPath(root, gradleFile)
        if (fileExists(gradlePath)) {
            String gradle = readFile(file: gradlePath)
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
    String executable = fileExists(projectPath(root, wrapperName))
        ? projectPath(root, wrapperName)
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

private String detectPackageManager(String root) {
    // Keep each path as a String when calling Jenkins' fileExists step.
    List<String> found = []
    String packageLock = projectPath(root, 'package-lock.json').toString()
    String shrinkwrap = projectPath(root, 'npm-shrinkwrap.json').toString()
    String yarnLock = projectPath(root, 'yarn.lock').toString()
    String pnpmLock = projectPath(root, 'pnpm-lock.yaml').toString()
    String bunLock = projectPath(root, 'bun.lock').toString()
    String bunLockBinary = projectPath(root, 'bun.lockb').toString()

    if (fileExists(packageLock) || fileExists(shrinkwrap)) {
        found << 'npm'
    }
    if (fileExists(yarnLock)) found << 'yarn'
    if (fileExists(pnpmLock)) found << 'pnpm'
    if (fileExists(bunLock) || fileExists(bunLockBinary)) {
        found << 'bun'
    }

    found = found.unique()

    if (found.size() > 1) return 'ambiguous'
    return found ? found[0] : 'npm'
}

private String detectNodeVersion(String root, String packageJson) {
    String nvmrcPath = projectPath(root, '.nvmrc')
    if (fileExists(nvmrcPath)) {
        return readFile(file: nvmrcPath).trim()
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

private String projectPath(String root, String file) {
    root == '.' ? file : "${root}/${file}"
}
