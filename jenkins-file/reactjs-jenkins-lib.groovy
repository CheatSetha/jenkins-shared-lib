@Library('shared-lib@master') _

pipeline {
    agent any

    stages {
        stage('Clone Code') {
            steps {
                git 'https://github.com/CheatSetha/reactjs-devop8-template'
            }
        }

        stage('SonarQube Analysis') {
            steps {
                sonarScan('react-js', 'react-js', '1.0.0')
            }
        }

        stage('Quality Gate') {
            steps {
                script {
                    def qg = waitForQualityGate()
                    if (qg.status != 'OK') {
                        error "Pipeline aborted due to quality gate failure: ${qg.status}"
                    }
                }
            }
        }

        stage("Build"){
            steps{
               script{
                def imageName = dockerBuild(
                    imageName: 'lib-react-jenkin', 
                    imageTag: 'v1.0.0',
                    dockerfile: "lib.Dockerfile" ,
                    template: "react.Dockerfile"
                )
               }
            }
        }

        // stage('Deploy') {
        //     steps {
        //         sh '''
        //             docker rm -f react-cont || true
        //             docker run -dp 3005:80 --name react-cont jenkins-react
        //         '''
        //     }
        // }
    }
}