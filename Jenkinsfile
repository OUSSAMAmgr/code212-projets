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

        // Chantier 06 (amélioration mesurée) : les deux contrôles d'intégration sont indépendants,
        // ils tournent en parallèle, chacun avec son dossier de rapports.
        stage('Contrôles d’intégration (chantiers 01 et 02)') {
            environment {
                MAVEN_OPTS = '-Xmx256m'
            }
            parallel {
                stage('Persistance PostgreSQL (chantier 01)') {
                    steps {
                        sh 'mvn -B failsafe:integration-test failsafe:verify -Dit.test=DepotJdbcIT -Dit.rapports=target/failsafe-pg'
                    }
                    post {
                        always {
                            junit allowEmptyResults: true, testResults: 'target/failsafe-pg/TEST-*.xml'
                        }
                    }
                }
                stage('Vérification Pact fournisseur (chantier 02)') {
                    steps {
                        sh 'mvn -B failsafe:integration-test failsafe:verify -Dit.test=FournisseurResultatBuildPactIT -Dit.rapports=target/failsafe-pact'
                    }
                    post {
                        always {
                            junit allowEmptyResults: true, testResults: 'target/failsafe-pact/TEST-*.xml'
                        }
                    }
                }
            }
        }

        stage('Image, SBOM et provenance (chantier 03)') {
            steps {
                script {
                    env.IMAGE_REPO = 'localhost:5000/code212-projets'
                    sh "docker build --build-arg GIT_SHA=${env.GIT_SHA} --build-arg BUILD_NUMBER=${env.BUILD_NUMBER} -t ${env.IMAGE_REPO}:${env.GIT_SHA} ."
                    sh "docker push ${env.IMAGE_REPO}:${env.GIT_SHA}"
                    env.IMAGE_DIGEST = sh(returnStdout: true,
                        script: "docker inspect --format '{{index .RepoDigests 0}}' ${env.IMAGE_REPO}:${env.GIT_SHA} | cut -d@ -f2").trim()
                }
                echo "Image publiée : ${env.IMAGE_REPO}@${env.IMAGE_DIGEST} (commit ${env.GIT_SHA})"
                sh """python3 scripts/provenance.py --sha ${env.GIT_SHA} --job ${env.JOB_NAME} --build ${env.BUILD_NUMBER} \
                      --image ${env.IMAGE_REPO} --digest ${env.IMAGE_DIGEST} \
                      --jar target/reservations-1.0.0.jar --sbom target/bom.json --out target/provenance.json"""
                archiveArtifacts artifacts: 'target/provenance.json, target/bom.json, target/reservations-1.0.0.jar',
                                 fingerprint: true
            }
        }

        stage('Vérification du digest avant promotion') {
            steps {
                sh '''#!/bin/bash
                    set -eo pipefail
                    CANDIDATE=$(grep -v '^#' promotion/image-candidate.txt | grep -v '^[[:space:]]*$' | head -1 || true)
                    if [ -z "$CANDIDATE" ]; then CANDIDATE="code212-projets:${GIT_SHA}"; fi
                    python3 scripts/verifier_digest.py --provenance target/provenance.json \
                        --candidate "$CANDIDATE" --registry http://registry:5000 --sha "${GIT_SHA}" \
                        | tee target/verification-digest.log
                '''
            }
            post {
                always {
                    archiveArtifacts allowEmptyArchive: true, artifacts: 'target/verification-digest.log'
                }
            }
        }

        stage('Proposition GitOps de recette (chantier 04)') {
            steps {
                sh """python3 scripts/proposer_gitops.py --sha ${env.GIT_SHA} --build ${env.BUILD_NUMBER} \
                      --digest ${env.IMAGE_DIGEST} --out target/kustomization-recette.yaml"""
                archiveArtifacts artifacts: 'target/kustomization-recette.yaml', fingerprint: true
            }
        }

        stage('Promotion') {
            steps {
                echo "PROMOTION AUTORISÉE pour ${env.GIT_SHA} : tests, persistance, contrat et digest ${env.IMAGE_DIGEST} validés."
            }
        }
    }

    post {
        failure {
            echo "PROMOTION BLOQUÉE pour ${env.GIT_SHA} : un contrôle a échoué (voir le stage en rouge)."
        }
    }
}
