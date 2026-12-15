pipeline {
    agent any

    options {
        skipDefaultCheckout()
        timestamps()
        buildDiscarder(logRotator(numToKeepStr: '50'))
    }

    triggers {
        // Jenkins tourne en local : aucun webhook GitHub ne peut l'atteindre, on interroge le dépôt.
        pollSCM('H/2 * * * *')
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
                script {
                    env.GIT_SHA = sh(returnStdout: true, script: 'git rev-parse HEAD').trim()
                    currentBuild.description = "sha ${env.GIT_SHA.take(12)}"
                }
                echo "Révision construite : ${env.GIT_SHA} (build #${env.BUILD_NUMBER}, job ${env.JOB_NAME})"
            }
        }

        stage('Vérification Maven') {
            steps {
                sh 'mvn -B clean verify'
            }
            post {
                always {
                    junit allowEmptyResults: true,
                          testResults: 'target/surefire-reports/TEST-*.xml, target/failsafe-reports/TEST-*.xml'
                }
            }
        }

        stage('Archivage') {
            steps {
                archiveArtifacts artifacts: 'target/reservations-1.0.0.jar', fingerprint: true
            }
        }
    }
}
