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

        stage('Tests unitaires et contrat consommateur') {
            steps {
                sh 'mvn -B clean package'
            }
            post {
                always {
                    junit allowEmptyResults: true, testResults: 'target/surefire-reports/TEST-*.xml'
                    archiveArtifacts allowEmptyArchive: true, artifacts: 'target/pacts/*.json'
                }
            }
        }

        stage('Persistance PostgreSQL (chantier 01)') {
            steps {
                sh 'mvn -B failsafe:integration-test failsafe:verify -Dit.test=DepotJdbcIT'
            }
            post {
                always {
                    junit allowEmptyResults: true, testResults: 'target/failsafe-reports/TEST-*DepotJdbcIT.xml'
                }
            }
        }

        stage('Vérification Pact fournisseur (chantier 02)') {
            steps {
                sh 'mvn -B failsafe:integration-test failsafe:verify -Dit.test=FournisseurResultatBuildPactIT'
            }
            post {
                always {
                    junit allowEmptyResults: true, testResults: 'target/failsafe-reports/TEST-*PactIT.xml'
                }
            }
        }

        stage('Promotion') {
            steps {
                archiveArtifacts artifacts: 'target/reservations-1.0.0.jar', fingerprint: true
                echo "PROMOTION AUTORISÉE pour ${env.GIT_SHA} : tests, persistance et contrat validés."
            }
        }
    }

    post {
        failure {
            echo "PROMOTION BLOQUÉE pour ${env.GIT_SHA} : un contrôle a échoué (voir le stage en rouge)."
        }
    }
}
