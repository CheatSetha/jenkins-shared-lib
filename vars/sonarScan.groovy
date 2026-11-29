def call(String name, String key, String version) {
    def scannerHome = tool 'sonar-scanner'

    withSonarQubeEnv(
        credentialsId: 'SONAR-TOKEN',
        installationName: 'SonarQube' // Must exactly match the configured server name
    ) {
        sh """
            "\${scannerHome}/bin/sonar-scanner" \
              -Dsonar.projectKey=${key} \
              -Dsonar.projectName="${name}" \
              -Dsonar.projectVersion=${version}
        """
    }
}