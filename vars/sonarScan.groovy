def call(String name,String key ,String version){
        withSonarQubeEnv(credentialsId: 'SONAR-TOKEN',
         installationName: 'sonar-scanner') {
                script{
                    // def projectKey = 'reactjs-devops13-template' 
                    // def projectName = 'ReactjsDevOps13template'
                    // def projectVersion = '1.0.0' 
                    sh """
                    ${scannerHome}/bin/sonar-scanner \
                    -Dsonar.projectKey=${key} \
                    -Dsonar.projectName="${name}" \
                    -Dsonar.projectVersion=${version} \
                     """   
                        
                        }
            }
}