@Library('shared-lib@master') _

def projectScan = [:]

pipeline {
    agent any

    environment {
        TELEGRAM_CHAT_ID = '957846526'
    }

    stages {
        stage('Clone Code') {
            steps {
                script {
                    env.CURRENT_STAGE = 'Clone Code'
                    telegramNotification(
                        credentialsId: 'telegram-bot-token',
                        message: "🚀 ${env.CURRENT_STAGE} started | ${env.JOB_NAME} #${env.BUILD_NUMBER}"
                    )
                }
                git 'https://github.com/CheatSetha/reactjs-devop8-template'
            }
        }

        stage('Identify Project Type') {
            steps {
                script {
                    env.CURRENT_STAGE = 'Identify Project Type'
                    telegramNotification(
                        credentialsId: 'telegram-bot-token',
                        message: "🚀 ${env.CURRENT_STAGE} started | ${env.JOB_NAME} #${env.BUILD_NUMBER}"
                    )

                    projectScan = porjectTypeScanner('.')
                    echo "Detected project: ${projectScan.projectType}"
                    echo "Frameworks: ${projectScan.frameworks}"
                    echo "Build tool: ${projectScan.buildTool}"

                    if (projectScan.projectType == 'unknown' || projectScan.projectType == 'multi') {
                        error "This pipeline expects one React or Spring Boot project. Detected: ${projectScan.projectType}"
                    }

                    def reactComponent = projectScan.components.find { it.framework == 'React' }
                    if (reactComponent) {
                        echo "Node.js version requested: ${reactComponent.runtimeVersion}"
                        sh 'node --version'

                        if (reactComponent.buildTool == 'ambiguous') {
                            error 'Found lock files for multiple package managers. Keep only the lock file for the package manager this project uses.'
                        }

                        switch (reactComponent.buildTool) {
                            case 'npm':
                                sh 'npm --version'
                                break
                            case 'yarn':
                                sh 'yarn --version'
                                break
                            case 'pnpm':
                                sh 'pnpm --version'
                                break
                            case 'bun':
                                sh 'bun --version'
                                break
                            default:
                                error "Unsupported React package manager: ${reactComponent.buildTool}"
                        }
                    }

                    def springComponent = projectScan.components.find { it.framework == 'Spring Boot' }
                    if (springComponent) {
                        echo "Spring Boot build tool: ${springComponent.buildTool}"
                        sh "\"${springComponent.executable}\" --version"
                    }
                }
            }
        }

        stage('SonarQube Analysis') {
            steps {
                script {
                    env.CURRENT_STAGE = 'SonarQube Analysis'
                    telegramNotification(
                        credentialsId: 'telegram-bot-token',
                        message: "🚀 ${env.CURRENT_STAGE} started | ${env.JOB_NAME} #${env.BUILD_NUMBER} | ${projectScan.projectType}"
                    )

                    if (projectScan.projectType == 'react') {
                        // Keeps your existing React scanner call.
                        sonarScan('react-js', 'react-js', '1.0.0')
                    } else {
                        // Spring Boot uses the map form from the updated vars/sonarScan.groovy.
                        def springComponent = projectScan.components.find { it.framework == 'Spring Boot' }
                        if (springComponent.buildTool == 'maven') {
                            sh "\"${springComponent.executable}\" -B -DskipTests package"
                        } else {
                            sh "\"${springComponent.executable}\" classes"
                        }

                        String javaBinaries = springComponent.buildTool == 'maven'
                            ? 'target/classes'
                            : 'build/classes/java/main'

                        sonarScan(
                            name: 'spring-boot',
                            key: 'spring-boot',
                            version: '1.0.0',
                            server: 'SonarQube',
                            scannerTool: 'sonar-scanner',
                            sources: 'src/main',
                            javaBinaries: javaBinaries
                        )
                    }
                }
            }
        }

        stage('Quality Gate') {
            steps {
                script {
                    env.CURRENT_STAGE = 'Quality Gate'
                    telegramNotification(
                        credentialsId: 'telegram-bot-token',
                        message: "🚀 ${env.CURRENT_STAGE} started | ${env.JOB_NAME} #${env.BUILD_NUMBER}"
                    )

                    def qg = waitForQualityGate()
                    if (qg.status != 'OK') {
                        error "Pipeline aborted due to quality gate failure: ${qg.status}"
                    }
                }
            }
        }

        stage('Build') {
            steps {
                script {
                    env.CURRENT_STAGE = 'Build'
                    telegramNotification(
                        credentialsId: 'telegram-bot-token',
                        message: "🚀 ${env.CURRENT_STAGE} started | ${env.JOB_NAME} #${env.BUILD_NUMBER} | ${projectScan.projectType}"
                    )

                    String imageName = projectScan.projectType == 'spring-boot'
                        ? 'lib-spring-jenkin'
                        : 'lib-react-jenkin'
                    String template = projectScan.projectType == 'spring-boot'
                        ? 'spring.Dockerfile'
                        : 'react.Dockerfile'

                    dockerBuild(
                        imageName: imageName,
                        imageTag: 'v1.0.0',
                        dockerfile: 'lib.Dockerfile',
                        template: template
                    )
                }
            }
        }

        // stage('Deploy') {
        //     steps {
        //         script {
        //             env.CURRENT_STAGE = 'Deploy'
        //             telegramNotification(
        //                 credentialsId: 'telegram-bot-token',
        //                 message: "🚀 ${env.CURRENT_STAGE} started | ${env.JOB_NAME} #${env.BUILD_NUMBER}"
        //             )
        //         }
        //         sh '''
        //             docker rm -f react-cont || true
        //             docker run -dp 3005:80 --name react-cont jenkins-react
        //         '''
        //     }
        // }
    }

    post {
        success {
            script {
                telegramNotification(
                    credentialsId: 'telegram-bot-token',
                    message: "✅ Pipeline succeeded | ${env.JOB_NAME} #${env.BUILD_NUMBER} | ${env.BUILD_URL}"
                )
            }
        }
        failure {
            script {
                telegramNotification(
                    credentialsId: 'telegram-bot-token',
                    message: "❌ Pipeline failed at '${env.CURRENT_STAGE ?: 'startup'}' | ${env.JOB_NAME} #${env.BUILD_NUMBER} | ${env.BUILD_URL}"
                )
            }
        }
        aborted {
            script {
                telegramNotification(
                    credentialsId: 'telegram-bot-token',
                    message: "⏹ Pipeline aborted | ${env.JOB_NAME} #${env.BUILD_NUMBER} | ${env.BUILD_URL}"
                )
            }
        }
    }
}
