pipeline {
    agent any

    parameters {
        choice(
            name: 'APP_ENV',
            choices: ['dev', 'test'],
            description: 'Выбор окружения конфигурации приложения (dev или test)'
        )
    }

    stages {
        stage('Validate Environment') {
            steps {
                script {
                    if (!(params.APP_ENV in ['dev', 'test'])) {
                        error("Неподдерживаемое окружение: ${params.APP_ENV}")
                    }
                    def configPath = "config/${params.APP_ENV}.properties"
                    if (!fileExists(configPath)) {
                        error("Файл конфигурации не найден: ${configPath}")
                    }
                    echo "Выбрано окружение: ${params.APP_ENV} (конфигурация: ${configPath})"
                }
            }
        }

        stage('Build') {
            steps {
                sh 'mvn compile'
            }
        }

        stage('Static Analysis') {
            steps {
                sh 'mvn checkstyle:check'
            }
        }

        stage('Test') {
            steps {
                sh 'mvn test'
            }
        }

        stage('Package') {
            steps {
                sh 'mvn package -DskipTests'
            }
        }

        stage('Verify & Run with Config') {
            steps {
                withCredentials([string(credentialsId: 'food-delivery-admin-secret', variable: 'ADMIN_PROMO_SECRET')]) {
                    sh "java -Dapp.config=config/${params.APP_ENV}.properties -jar target/lab07-1.0-SNAPSHOT.jar"
                }
            }
        }
    }
}
