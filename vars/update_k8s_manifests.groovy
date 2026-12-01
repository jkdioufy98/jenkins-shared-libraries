#!/usr/bin/env groovy

def call(Map config = [:]) {
    def imageTag      = config.imageTag      ?: error("Image tag is required")
    def manifestsPath = config.manifestsPath ?: 'kubernetes'
    def gitCredentials = config.gitCredentials ?: 'github-credentials'
    def gitUserName   = config.gitUserName   ?: 'Jenkins CI'
    def gitUserEmail  = config.gitUserEmail  ?: 'jenkins@example.com'
    // Nouveaux paramètres : quels composants ont changé ?
    def updateBackend  = config.updateBackend  ?: false
    def updateFrontend = config.updateFrontend ?: false

    if (!updateBackend && !updateFrontend) {
        echo "No component changed — skipping Kubernetes manifest update."
        return
    }

    echo "Updating Kubernetes manifests with image tag: ${imageTag}"
    echo "Update backend: ${updateBackend} | Update frontend: ${updateFrontend}"

    withCredentials([usernamePassword(
        credentialsId: gitCredentials,
        usernameVariable: 'GIT_USERNAME',
        passwordVariable: 'GIT_PASSWORD'
    )]) {
        sh """
            git config user.name "${gitUserName}"
            git config user.email "${gitUserEmail}"
        """

        sh """
            ${updateBackend ? "sed -i 's|image: jkdioufy98/mboolo-backend:.*|image: jkdioufy98/mboolo-backend:${imageTag}|g' ${manifestsPath}/mboolo-backend-deployment.yaml" : "echo 'Backend unchanged, skipping manifest update'"}

            ${updateFrontend ? "if [ -f '${manifestsPath}/mboolo-frontend-deployment.yaml' ]; then sed -i 's|image: jkdioufy98/mboolo-frontend:.*|image: jkdioufy98/mboolo-frontend:${imageTag}|g' ${manifestsPath}/mboolo-frontend.yaml; fi" : "echo 'Frontend unchanged, skipping manifest update'"}

            if git diff --quiet; then
                echo "No changes to commit"
            else
                git add ${manifestsPath}/*.yaml
                git commit -m "Update image tags to ${imageTag} [ci skip]"
                git remote set-url origin https://\${GIT_USERNAME}:\${GIT_PASSWORD}@github.com/jkdioufy98/mboolo.git
                git push origin HEAD:\${GIT_BRANCH}
            fi
        """
    }
}
