pipeline {
    agent any
    environment {
        AWS_REGION     = 'ap-south-1'
        CLUSTER_NAME   = 'vaultpulse-eks-cluster'
        DOCKER_USER    = 'premananddalvi2005'
        FRONTEND_IMAGE = "${DOCKER_USER}/vaultpulse-frontend"
        BACKEND_IMAGE  = "${DOCKER_USER}/vaultpulse-backend"
        IMAGE_TAG      = "${BUILD_NUMBER}"
    }
    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }
        stage('Maven Build') {
            steps {
                sh 'cd backend && chmod +x mvnw && ./mvnw clean package -DskipTests'
            }
        }
        stage('SonarQube Scan') {
            steps {
                withSonarQubeEnv('sonar-server') {
                    sh 'cd backend && ./mvnw org.sonarsource.scanner.maven:sonar-maven-plugin:sonar -Dsonar.projectKey=vaultpulse-backend -Dsonar.host.url=$SONAR_HOST_URL -Dsonar.token=$SONAR_AUTH_TOKEN'
                }
            }
        }
        stage('Docker Build') {
            steps {
                sh """
                    docker build -t ${FRONTEND_IMAGE}:${IMAGE_TAG} -t ${FRONTEND_IMAGE}:latest ./frontend
                    docker build -t ${BACKEND_IMAGE}:${IMAGE_TAG} -t ${BACKEND_IMAGE}:latest ./backend
                """
            }
        }
        stage('Trivy Scan') {
            steps {
                sh """
                    TMPDIR=/var/tmp trivy image --severity HIGH,CRITICAL --exit-code 0 --scanners vuln --pkg-types os ${FRONTEND_IMAGE}:${IMAGE_TAG}
                    TMPDIR=/var/tmp trivy image --severity HIGH,CRITICAL --exit-code 0 --scanners vuln --pkg-types os ${BACKEND_IMAGE}:${IMAGE_TAG}
                """
            }
        }
        stage('Docker Hub Push') {
            steps {
                withCredentials([usernamePassword(credentialsId: 'dockerhub', usernameVariable: 'DH_USER', passwordVariable: 'DH_PASS')]) {
                    sh '''
                        set +x
                        echo "$DH_PASS" | docker login -u "$DH_USER" --password-stdin
                        docker push ${FRONTEND_IMAGE}:${IMAGE_TAG}
                        docker push ${FRONTEND_IMAGE}:latest
                        docker push ${BACKEND_IMAGE}:${IMAGE_TAG}
                        docker push ${BACKEND_IMAGE}:latest
                        docker logout
                    '''
                }
            }
        }
        stage('Deploy to EKS') {
            steps {
                sh """
                    aws eks update-kubeconfig --region ${AWS_REGION} --name ${CLUSTER_NAME}
                    kubectl create namespace vaultpulse --dry-run=client -o yaml | kubectl apply -f -
                    kubectl apply -f k8s/ --recursive
                    kubectl set image deployment/vaultpulse-backend backend=${BACKEND_IMAGE}:${IMAGE_TAG} -n vaultpulse
                    kubectl set image deployment/vaultpulse-frontend frontend=${FRONTEND_IMAGE}:${IMAGE_TAG} -n vaultpulse
                    kubectl rollout status statefulset/postgres-db -n vaultpulse --timeout=180s
                    kubectl rollout status deployment/vaultpulse-backend -n vaultpulse --timeout=180s
                    kubectl rollout status deployment/vaultpulse-frontend -n vaultpulse --timeout=180s
                    kubectl get pods -n vaultpulse
                    kubectl get ingress -n vaultpulse
                """
            }
        }
    }
    post {
        always {
            sh "docker rmi -f ${FRONTEND_IMAGE}:${IMAGE_TAG} ${BACKEND_IMAGE}:${IMAGE_TAG} || true"
        }
    }
}
