// Same pipeline as .github/workflows/ci.yml, for teams on Jenkins.
// Needs tools named 'jdk17' and 'maven3', Node 18 on the agent, and (optionally) a SonarQube server named 'sonarqube'.
pipeline {
    agent any
    tools {
        jdk 'jdk17'
        maven 'maven3'
    }
    options {
        timeout(time: 45, unit: 'MINUTES')
    }
    stages {
        stage('Backend: build & test') {
            steps {
                sh 'mvn -B verify'
            }
            post {
                always {
                    junit allowEmptyResults: true, testResults: '**/target/surefire-reports/*.xml'
                }
            }
        }
        stage('Frontend: test & build') {
            environment {
                CYPRESS_INSTALL_BINARY = '0'
            }
            steps {
                dir('hff-client') {
                    sh 'npm ci'
                    sh 'npm run test:ci'
                    sh 'npm run build'
                }
            }
        }
        stage('SonarQube') {
            when {
                expression { return env.SONAR_ENABLED == 'true' }
            }
            steps {
                withSonarQubeEnv('sonarqube') {
                    sh 'mvn -B org.jacoco:jacoco-maven-plugin:prepare-agent verify sonar:sonar'
                }
            }
        }
        stage('Docker images') {
            steps {
                sh 'cp -n .env.example .env || true'
                sh 'docker compose build'
            }
        }
    }
}
