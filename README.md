# Jenkins Shared Library

Reusable Jenkins pipeline steps and helpers for keeping CI/CD pipelines clean and consistent.

## Getting Started

Add this shared library to your Jenkins configuration, then use it in a `Jenkinsfile`:

```groovy
@Library('jenkins-shared-lib') _

pipeline {
    agent any

    stages {
        stage('Example') {
            steps {
                echo 'Hello from the shared library!'
            }
        }
    }
}