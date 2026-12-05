def call(String name, String key, String version) {
    call([name: name, key: key, version: version])
}

def call(Map config = [:]) {
    String projectName = config.name?.toString()
    String projectKey = config.key?.toString()
    String projectVersion = (config.version ?: env.BUILD_NUMBER ?: '1.0.0').toString()

    if (!projectName || !projectKey) {
        error 'sonarScan requires name and key.'
    }

    String scannerHome = tool((config.scannerTool ?: 'sonar-scanner').toString())
    Map sonarOptions = [installationName: (config.server ?: 'SonarQube').toString()]
    if (config.credentialsId) {
        sonarOptions.credentialsId = config.credentialsId.toString()
    }

    List<String> scannerEnv = [
        "SONAR_SCANNER_HOME=${scannerHome}",
        "SONAR_PROJECT_NAME=${projectName}",
        "SONAR_PROJECT_KEY=${projectKey}",
        "SONAR_PROJECT_VERSION=${projectVersion}"
    ]

    [
        sources: 'SONAR_SOURCES',
        javaBinaries: 'SONAR_JAVA_BINARIES'
    ].each { configKey, envName ->
        if (config[configKey]) {
            scannerEnv << "${envName}=${config[configKey]}"
        }
    }

    withSonarQubeEnv(sonarOptions) {
        withEnv(scannerEnv) {
            sh '''
                set -- "$SONAR_SCANNER_HOME/bin/sonar-scanner" \\
                  "-Dsonar.projectName=$SONAR_PROJECT_NAME" \\
                  "-Dsonar.projectKey=$SONAR_PROJECT_KEY" \\
                  "-Dsonar.projectVersion=$SONAR_PROJECT_VERSION"

                [ -z "${SONAR_SOURCES:-}" ] || set -- "$@" "-Dsonar.sources=$SONAR_SOURCES"
                [ -z "${SONAR_JAVA_BINARIES:-}" ] || set -- "$@" "-Dsonar.java.binaries=$SONAR_JAVA_BINARIES"

                exec "$@"
            '''
        }
    }
}
