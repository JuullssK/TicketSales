pipeline {
    agent any
    options { skipDefaultCheckout(true) }
    parameters {
        choice(name: 'APP_ENV', choices: ['dev', 'test'], description: 'Окружение приложения')
    }
    environment {
        MAVEN_CMD = 'C:\\Program Files\\apache-maven-3.10.0\\bin\\mvn.cmd'
    }
    stages {
        stage('Получение проекта') { steps { checkout scm } }
        stage('Компиляция') { steps { bat 'call "%MAVEN_CMD%" clean compile' } }
        stage('Статический анализ') { steps { bat 'call "%MAVEN_CMD%" checkstyle:check' } }
        stage('Тесты') { steps { bat 'call "%MAVEN_CMD%" test' } }
        stage('Сборка JAR') { steps { bat 'call "%MAVEN_CMD%" package -DskipTests' } }
        stage('Проверка конфигурации') {
            steps {
                script {
                    if (!(params.APP_ENV in ['dev', 'test'])) {
                        error('Неподдерживаемое окружение')
                    }
                }
                    withCredentials([string(credentialsId: 'ticketsales-lr7-cancel',
                            variable: 'CANCEL_ORDER_TOKEN')]) {
                        bat "@echo off\njava -Dapp.config=config/${params.APP_ENV}.properties -jar target\\ticket-system-1.0.jar"
                    }
            }
        }
    }
    post {
        always { junit 'target/surefire-reports/*.xml' }
        success { echo 'Сборка и проверка конфигурации завершены успешно.' }
        failure { echo 'Ошибка сборки. Откройте вывод консоли.' }
    }
}
