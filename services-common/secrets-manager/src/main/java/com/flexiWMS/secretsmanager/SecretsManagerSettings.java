package com.flexiWMS.secretsmanager;

public interface SecretsManagerSettings {

    SecretsSource getSecretsSource();

    class SecretsManagerFileSettings implements SecretsManagerSettings {
        private String rootPath;

        public SecretsManagerFileSettings(String rootPath) {
            this.rootPath = rootPath;
        }

        public String getRootPath() {
            return rootPath;
        }

        @Override
        public SecretsSource getSecretsSource() {
            return SecretsSource.FILES;
        }
    }

    class MultiSecretsManagerFileSettings implements SecretsManagerSettings {
        private String rootPath;
        private String multiSecretFileName;

        public MultiSecretsManagerFileSettings(String rootPath, String multiSecretFileName) {
            this.rootPath = rootPath;
            this.multiSecretFileName = multiSecretFileName;
        }

        public String getRootPath() {
            return rootPath;
        }

        public String getMultiSecretFileName() {
            return multiSecretFileName;
        }

        @Override
        public SecretsSource getSecretsSource() {
            return SecretsSource.MULTI_FILE;
        }
    }
}
