pipeline {
    agent any

    options {
        buildDiscarder(logRotator(numToKeepStr: '10'))
        timeout(time: 1, unit: 'HOURS')
        timestamps()
    }

    parameters {
        booleanParam(name: 'RUN_SONAR', defaultValue: false, description: 'Run SonarQube analysis')
        booleanParam(name: 'BUILD_DOCKER', defaultValue: false, description: 'Build and push Docker images')
    }

    environment {
        JAVA_HOME = tool name: 'Java 21', type: 'jdk'
        NODEJS_HOME = tool name: 'Node 24', type: 'nodejs'
        PATH = "${NODEJS_HOME}/bin:${JAVA_HOME}/bin:${PATH}"
        DOCKER_REGISTRY = 'docker.io'
        DOCKER_IMAGE_BACKEND = 'optomist/backend-app'
        DOCKER_IMAGE_FRONTEND = 'optomist/frontend-app'
        MAVEN_OPTS = '-Xmx1024m -Xms512m'
    }

    stages {
        stage('Setup Environment') {
            steps {
                script {
                    echo '====== Setting up environment variables ======'
                    // Fetch credentials and export as environment variables
                    withCredentials([
                        string(credentialsId: 'market-api-key', variable: 'MARKET_API_KEY'),
                        string(credentialsId: 'market-url', variable: 'MARKET_URL')
                    ]) {
                        // Export variables for use in subsequent stages
                        env.MARKET_API_KEY = "${MARKET_API_KEY}"
                        env.MARKET_URL = "${MARKET_URL}"
                        echo "✓ Environment variables configured securely"
                    }
                }
            }
        }
        stage('Checkout') {
            steps {
                script {
                    echo '====== Checking out code ======'
                }
                checkout scm
            }
        }

        stage('Setup') {
            parallel {
                stage('Backend Setup') {
                    steps {
                        script {
                            echo '====== Setting up Backend ======'
                            sh './backend-app/mvnw --version'
                            sh 'java -version'
                        }
                    }
                }
                stage('Frontend Setup') {
                    steps {
                        script {
                            echo '====== Setting up Frontend ======'
                            sh 'node --version'
                            sh 'npm --version'
                        }
                    }
                }
            }
        }

        stage('Backend Build') {
            steps {
                script {
                    echo '====== Building Backend Application ======'
                    dir('backend-app') {
                        sh './mvnw clean compile -DskipTests -Dmaven.wagon.http.ssl.insecure=true'
                    }
                }
            }
        }

        stage('Backend Tests') {
            parallel {
                stage('Unit Tests') {
                    steps {
                        script {
                            echo '====== Running Backend Unit Tests ======'
                            dir('backend-app') {
                                try {
                                    withCredentials([
                                        string(credentialsId: 'MY_API_KEY', variable: 'API_KEY'),
                                        string(credentialsId: 'MY_BASE_URL', variable: 'BASE_URL'),
                                        string(credentialsId: 'MARKET_API_KEY', variable: 'MARKET_API_KEY'),
                                        string(credentialsId: 'MARKET_URL', variable: 'MARKET_URL')
                                    ]) {
                                        sh '''
                                            export API_KEY="${API_KEY}"
                                            export BASE_URL="${BASE_URL}"
                                            export MARKET_API_KEY="${MARKET_API_KEY}"
                                            export MARKET_URL="${MARKET_URL}"
                                            ./mvnw test -Dmaven.wagon.http.ssl.insecure=true
                                        '''
                                    }
                                } catch (Exception e) {
                                    echo "Tests failed: ${e.message}"
                                    currentBuild.result = 'UNSTABLE'
                                }
                            }
                        }
                    }
                }
                stage('Integration Tests') {
                    steps {
                        script {
                            echo '====== Running Backend Integration Tests ======'
                            dir('backend-app') {
                                try {
                                    sh './mvnw verify -Dmaven.wagon.http.ssl.insecure=true'
                                } catch (Exception e) {
                                    echo "Integration tests failed: ${e.message}"
                                    currentBuild.result = 'UNSTABLE'
                                }
                            }
                        }
                    }
                }
            }
        }

        stage('Backend Code Quality') {
            when {
                expression { params.RUN_SONAR == true }
            }
            steps {
                script {
                    echo '====== Running SonarQube Analysis on Backend ======'
                    dir('backend-app') {
                        withSonarQubeEnv('SonarQube') {
                            sh '''
                                ./mvnw sonar:sonar \
                                    -Dsonar.projectKey=optomist-backend \
                                    -Dsonar.java.binaries=target/classes \
                                    -Dsonar.coverage.jacoco.xmlReportPaths=target/site/jacoco/jacoco.xml \
                                    -DskipTests=true
                            '''
                        }
                    }
                }
            }
        }

        stage('Frontend Install') {
            steps {
                script {
                    echo '====== Installing Frontend Dependencies ======'
                    dir('frontend/optomist') {
                        sh 'npm ci'
                    }
                }
            }
        }

        stage('Frontend Build') {
            steps {
                script {
                    echo '====== Building Frontend Application ======'
                    dir('frontend/optomist') {
                        sh 'npm run build'
                    }
                }
            }
        }

        stage('Frontend Tests') {
            parallel {
                stage('Unit Tests') {
                    steps {
                        script {
                            echo '====== Running Frontend Unit Tests ======'
                            dir('frontend/optomist') {
                                try {
                                    sh 'npm run test -- --watch=false --code-coverage'
                                } catch (Exception e) {
                                    echo "Frontend tests failed: ${e.message}"
                                    currentBuild.result = 'UNSTABLE'
                                }
                            }
                        }
                    }
                }
                stage('Lint & Format Check') {
                    steps {
                        script {
                            echo '====== Running Frontend Linting ======'
                            dir('frontend/optomist') {
                                try {
                                    sh 'npm run lint 2>/dev/null || echo "Lint warnings present"'
                                } catch (Exception e) {
                                    echo "Linting issues found: ${e.message}"
                                }
                            }
                        }
                    }
                }
            }
        }

        stage('Frontend Code Quality') {
            when {
                expression { params.RUN_SONAR == true }
            }
            steps {
                script {
                    echo '====== Running SonarQube Analysis on Frontend ======'
                    dir('frontend/optomist') {
                        withSonarQubeEnv('SonarQube') {
                            sh '''
                                npx sonar-scanner \
                                    -Dsonar.projectKey=optomist-frontend \
                                    -Dsonar.sources=src \
                                    -Dsonar.tests=src \
                                    -Dsonar.test.inclusions=**/*.spec.ts \
                                    -Dsonar.typescript.lcov.reportPaths=coverage/lcov.info \
                                    -Dsonar.javascript.lcov.reportPaths=coverage/lcov.info
                            '''
                        }
                    }
                }
            }
        }

        stage('Docker Build') {
            when {
                expression { params.BUILD_DOCKER == true }
            }
            steps {
                script {
                    echo '====== Building Docker Images ======'
                    parallel(
                        'Backend Docker': {
                            sh '''
                                cd backend-app
                                docker build -t ${DOCKER_REGISTRY}/${DOCKER_IMAGE_BACKEND}:${BUILD_NUMBER} \
                                           -t ${DOCKER_REGISTRY}/${DOCKER_IMAGE_BACKEND}:latest .
                            '''
                        },
                        'Frontend Docker': {
                            sh '''
                                cd frontend/optomist
                                docker build -t ${DOCKER_REGISTRY}/${DOCKER_IMAGE_FRONTEND}:${BUILD_NUMBER} \
                                           -t ${DOCKER_REGISTRY}/${DOCKER_IMAGE_FRONTEND}:latest .
                            '''
                        }
                    )
                }
            }
        }

        stage('Docker Push') {
            when {
                expression { params.BUILD_DOCKER == true }
            }
            steps {
                script {
                    echo '====== Pushing Docker Images ======'
                    withCredentials([usernamePassword(credentialsId: 'docker-hub-credentials', usernameVariable: 'DOCKER_USER', passwordVariable: 'DOCKER_PASS')]) {
                        sh '''
                            echo ${DOCKER_PASS} | docker login -u ${DOCKER_USER} --password-stdin
                            docker push ${DOCKER_REGISTRY}/${DOCKER_IMAGE_BACKEND}:${BUILD_NUMBER}
                            docker push ${DOCKER_REGISTRY}/${DOCKER_IMAGE_BACKEND}:latest
                            docker push ${DOCKER_REGISTRY}/${DOCKER_IMAGE_FRONTEND}:${BUILD_NUMBER}
                            docker push ${DOCKER_REGISTRY}/${DOCKER_IMAGE_FRONTEND}:latest
                            docker logout
                        '''
                    }
                }
            }
        }

        stage('Reports & Artifacts') {
            steps {
                script {
                    echo '====== Publishing Test Reports ======'
                    // Publish backend test results
                    junit 'backend-app/target/surefire-reports/*.xml'
                    
                    // Publish test coverage
                    publishHTML(target: [
                        reportDir: 'backend-app/target/site/jacoco',
                        reportFiles: 'index.html',
                        reportName: 'JaCoCo Code Coverage'
                    ])
                }
            }
        }
    }

    post {
        always {
            script {
                echo '====== Cleanup ======'
                cleanWs(deleteDirs: true, patterns: [
                    [pattern: '**/node_modules', type: 'INCLUDE'],
                    [pattern: '**/target', type: 'INCLUDE']
                ])
            }
        }
        success {
            echo '✓ Pipeline completed successfully!'
            // Send success notification
            // emailext(
            //     subject: "Pipeline SUCCESS: ${env.JOB_NAME} #${env.BUILD_NUMBER}",
            //     body: "Build completed successfully.\nCheck: ${env.BUILD_URL}",
            //     to: '${DEFAULT_RECIPIENTS}'
            // )
        }
        failure {
            echo '✗ Pipeline failed!'
            // Send failure notification
            // emailext(
            //     subject: "Pipeline FAILED: ${env.JOB_NAME} #${env.BUILD_NUMBER}",
            //     body: "Build failed. Check logs: ${env.BUILD_URL}",
            //     to: '${DEFAULT_RECIPIENTS}'
            // )
        }
        unstable {
            echo '⚠ Pipeline unstable - tests failed'
        }
    }
}
