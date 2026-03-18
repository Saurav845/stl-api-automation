// =============================================================================
//  Jenkinsfile — Sportstech API Automation Framework
//  Declarative Pipeline
//
//  Stages:
//    1. Checkout
//    2. Build & Compile
//    3. RestAssured + Allure Tests   (always runs)
//
//  Usage:
//    Normal CI build:
//      → Tick "Build Now"
// =============================================================================

pipeline {

    agent any

    // ── Build parameters ──────────────────────────────────────────────────
    parameters {
        // Which env to run RestAssured tests against
        choice(
            name: 'TEST_ENV',
            choices: ['prod', 'staging', 'dev'],
            description: 'Target environment for all tests'
        )
    }

    // ── Tool versions ─────────────────────────────────────────────────────
    tools {
        maven 'Maven 3.9'     // Configure in Jenkins → Global Tool Configuration
        jdk   'JDK 17'
    }

    // ── Environment variables ─────────────────────────────────────────────
    environment {
        // Allure results directory (matches allure.properties)
        ALLURE_RESULTS = 'target/allure-results'
    }

    stages {

        // ── Stage 1: Checkout ─────────────────────────────────────────────
        stage('Checkout') {
            steps {
                checkout scm
                echo "Branch: ${env.BRANCH_NAME ?: 'N/A'} | Env: ${params.TEST_ENV}"
            }
        }

        // ── Stage 2: Build & Compile ──────────────────────────────────────
        stage('Build & Compile') {
            steps {
                sh 'mvn clean compile test-compile -q -Denv=${TEST_ENV}'
            }
        }

        // ── Stage 3: RestAssured Tests + Allure Report ────────────────────
        // This stage is ALWAYS enabled — not gated by the performance param.
        stage('RestAssured Tests') {
            steps {
                sh """
                    mvn test \\
                        -Denv=${params.TEST_ENV} \\
                        -Dapp.env=${params.TEST_ENV} \\
                        --fail-at-end
                """
            }
            post {
                always {
                    // Generate and publish Allure report regardless of test outcome
                    sh 'mvn allure:report -q || true'
                    // Archive Allure HTML so it's browsable in Jenkins UI
                    publishHTML(target: [
                        reportName:  'Allure Report',
                        reportDir:   'target/site/allure-maven-plugin',
                        reportFiles: 'index.html',
                        keepAll:     true,
                        allowMissing: true,
                        alwaysLinkToLastBuild: true
                    ])
                    // Also archive raw Allure results for history/trend
                    archiveArtifacts(
                        artifacts: "${ALLURE_RESULTS}/**",
                        allowEmptyArchive: true
                    )
                }
            }
        }
    }

    // ── Post-build notifications ──────────────────────────────────────────
    post {
        success {
            echo "✅ All stages passed."
        }
        failure {
            echo "❌ Build FAILED. Check RestAssured test logs and Allure report."
        }
        always {
            // Clean workspace after each build to prevent disk fill-up
            cleanWs()
        }
    }
}
