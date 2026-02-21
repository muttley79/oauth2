/// <reference types="vite/client" />

interface ImportMetaEnv {
  readonly VITE_SERVERS?: string;
}

interface ImportMeta {
  readonly env: ImportMetaEnv;
}
