def call() {
    // echo 'Hello World'
    sh """
        whoami
        curl ifconfig.me
        echo 'Welcome to Shared Library'
    """
}