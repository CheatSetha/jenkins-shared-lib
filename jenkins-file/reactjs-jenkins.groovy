// frist clone code --> build image --> run container 
// git url : https://github.com/CheatSetha/reactjs-devop8-template

pipeline {
    agent any

    stages {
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
        stage("Deploy"){
            steps{
                sh """
                // to prevent error if container is not running, we use || true to ignore the error and re
                docker rm -f react-cont || true


                docker run -dp 3005:80 --name react-cont jenkins-react
                """
            }
        }
    }
}
