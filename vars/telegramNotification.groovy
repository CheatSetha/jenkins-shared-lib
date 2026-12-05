def call(Map config = [:]) {
    String tokenCredentialId = (config.credentialsId ?: 'telegram-bot-token').toString()
    String chatId = (config.chatId ?: env.TELEGRAM_CHAT_ID)?.toString()

    if (!chatId) {
        error 'Telegram chat ID is required. Pass chatId or configure TELEGRAM_CHAT_ID.'
    }

    String message = config.message?.toString() ?: """\uD83D\uDD14 Jenkins ${currentBuild.currentResult ?: 'RUNNING'}
Job: ${env.JOB_NAME}
Build: #${env.BUILD_NUMBER}
Branch: ${env.BRANCH_NAME ?: env.GIT_BRANCH ?: 'unknown'}
${env.BUILD_URL ?: ''}""".trim()

    try {
        withCredentials([string(credentialsId: tokenCredentialId, variable: 'TELEGRAM_BOT_TOKEN')]) {
            withEnv([
                "TELEGRAM_CHAT_ID=${chatId}",
                "TELEGRAM_MESSAGE=${message}"
            ]) {
                // Keep the token out of the curl command-line arguments.
                sh(script: '''
                    printf 'url = "https://api.telegram.org/bot%s/sendMessage"\\n' "$TELEGRAM_BOT_TOKEN" |
                    curl --config - --fail --silent --show-error \\
                      --request POST \\
                      --data-urlencode "chat_id=$TELEGRAM_CHAT_ID" \\
                      --data-urlencode "text=$TELEGRAM_MESSAGE"
                ''')
            }
        }
    } catch (Exception e) {
        echo "Telegram notification failed: ${e.message}"
        if (config.failOnError == true) {
            throw e
        }
    }
}
