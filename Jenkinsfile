pipeline {
    agent any

    options {
        disableConcurrentBuilds()
    }

    // The VM is on a private subnet, so GitHub cannot call Jenkins.
    // Jenkins asks GitHub every two minutes.
    triggers {
        pollSCM('H/2 * * * *')
    }

    stages {
        stage('Test') {
            steps {
                sh 'mvn -B test'
            }
        }
        stage('Package') {
            steps {
                sh 'mvn -B -DskipTests package'
            }
        }
        stage('Deploy') {
            steps {
                sh 'bash deploy.sh'
            }
        }
    }
}
