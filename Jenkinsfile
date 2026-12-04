pipeline {
  agent any
  tools { jdk 'Java 21'; maven 'Maven 3' }
  // Disposable test-only values; never reuse these in production.
  environment {
    MYSQL_DATABASE = 'assetsphere'
    MYSQL_USER = 'assetsphere'
    MYSQL_PASSWORD = 'ci-only-assetsphere-db-password'
    MYSQL_ROOT_PASSWORD = 'ci-only-assetsphere-root-password'
    DB_USER = 'assetsphere'
    DB_PASSWORD = 'ci-only-assetsphere-db-password'
    JWT_SECRET = 'QXNzZXRTcGhlcmUtZGV2ZWxvcG1lbnQtc2VjcmV0LXNpZ25pbmcta2V5LTEyMzQ1Njc4OTA='
    BOOTSTRAP_ADMIN_PASSWORD = 'assetsphere-ci-only-admin'
  }
  stages {
    stage('Verify') {
      steps {
        sh 'docker compose up -d --wait mysql'
        sh 'mvn -B clean verify'
      }
    }
    stage('Build image') {
      steps {
        sh 'docker build -t assetsphere:$BUILD_NUMBER .'
      }
    }
    stage('Publish') {
      when { branch 'main' }
      steps {
         echo 'Configure registry credentials and push policy for your environment.'
      }
    }
  }
  post {
    always {
      junit allowEmptyResults: true, testResults: 'target/surefire-reports/*.xml'
      sh 'docker compose down --remove-orphans || true'
    }
  }
}
