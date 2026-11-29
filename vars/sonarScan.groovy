def call(String name, String key, String version) {
    script {
        def scannerHome = tool 'sonar-scanner'

        withSonarQubeEnv(
            installationName: 'SonarQube',
            credentialsId: 'SONAR-TOKEN'
        ) {
            sh """
                '${scannerHome}/bin/sonar-scanner' \
                  -Dsonar.projectKey=${key} \
                  -Dsonar.projectName=${name} \
                  -Dsonar.projectVersion=${version}
            """
        }
    }
}