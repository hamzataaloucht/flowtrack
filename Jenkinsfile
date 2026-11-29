pipeline {
    agent any

    options {
        timeout(time: 30, unit: 'MINUTES')
        buildDiscarder(logRotator(numToKeepStr: '20'))
        disableConcurrentBuilds()
    }

    stages {
        stage('Build') {
            steps {
                sh 'chmod +x mvnw'
                sh './mvnw -B -ntp -Djavafx.platform=linux -DskipTests compile'
            }
        }
        stage('Unit tests') {
            steps {
                sh './mvnw -B -ntp -Djavafx.platform=linux test'
            }
            post {
                always { junit testResults: 'target/surefire-reports/*.xml', allowEmptyResults: true }
            }
        }
        stage('Integration tests + coverage') {
            steps {
                sh './mvnw -B -ntp -Djavafx.platform=linux verify'
            }
            post {
                always {
                    junit testResults: 'target/failsafe-reports/*.xml', allowEmptyResults: true
                    recordCoverage(tools: [[parser: 'JACOCO', pattern: 'target/site/jacoco/jacoco.xml']])
                }
            }
        }
    }
}
