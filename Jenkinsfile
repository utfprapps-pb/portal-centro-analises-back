pipeline {
    agent any
    environment {
        SPRING_PROFILES_ACTIVE="prod"
        SERVER_PORT=8810
        POSTGRESQL_CRED = credentials('postgres-id')
        DATABASE_URL="jdbc:postgresql://postgresql:5432/lab_ca"
        DATABASE_USERNAME="${POSTGRESQL_CRED_USR}"
        DATABASE_PASSWORD="${POSTGRESQL_CRED_PSW}"

        SPRING_FLYWAY_ENABLED=true

        FRONT_BASE_URL="https://lab-ca.app.pb.utfpr.edu.br"
        BACK_BASE_URL="https://lab-ca-api.app.pb.utfpr.edu.br/api"
        FRONT_PORT=""
        RUSTFS_CRED = credentials('lab-ca-rustfs-id')
        RUSTFS_ACCESS_KEY = "${RUSTFS_CRED_USR}"
        RUSTFS_SECRET_KEY = "${RUSTFS_CRED_PSW}"
        RUSTFS_URL = "http://rustfs:9000"
        RUSTFS_BUCKET = "lab-ca"
    }
    stages {
        stage('Docker Compose UP') {
            steps {
                sh 'docker compose -f docker-compose.yml up -d --build'
            }
        }
    }
    post {
        always {
            echo 'Build finished.'
        }
        success {
            echo 'Build succeeded.'
        }
        failure {
            echo 'Build failed.'
        }
    }
}
