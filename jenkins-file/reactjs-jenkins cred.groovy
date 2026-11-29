// frist clone code --> build image --> run container 
// git url : https://github.com/CheatSetha/reactjs-devop8-template

pipeline {
    agent any

    stages {
        // end
        stage('Environment'){
            IMAGE_NAME = "jenkins-react"
            VERSION = "v1.0"
            FULL_IMAGE_NAME = "${IMAGE_NAME}:${VERSION}"
            
        }
        stage('Clone Code') {
            steps {
                // git clone url branch:master
                git 'https://github.com/CheatSetha/reactjs-devop8-template'
            }
        }
        stage("Build"){
            steps{
                sh """
                    docker build -t jenkins-react -f prod.Dockerfile .
                """
            }
        }
        // add to docker hub 
        stage("Push to docker hub"){
            steps{
                wi
            }
        }
        stage("Deploy"){
            steps{
                sh """
                // to prevent error if container is not running, we use || true to ignore the error and remove the container if it exists
                docker rm -f react-cont || true


                docker run -dp 3005:80 --name react-cont jenkins-react
                """
            }
        }
    }
}
