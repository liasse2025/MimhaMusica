package com.example.minhamusica.util;

import android.content.Context;
import android.util.Log;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

// Ajustado para os imports da versão 1.3.30.jar ou similar (pacotes iniciais)
import com.acrcloud.rec.ACRCloudClient;
import com.acrcloud.rec.ACRCloudConfig;
import com.acrcloud.rec.IACRCloudListener; // Interface correta
import com.acrcloud.rec.ACRCloudResult;

public class AcrCloudDelegate implements IACRCloudListener {

    private static final String TAG = "AcrCloudDelegate";
    private ACRCloudClient acrCloudClient;
    private final RecognitionCallback callback;
    private boolean isInitialized = false;

    // CREDENCIAIS (FORNECIDAS PELO USUÁRIO)
    private static final String ACCESS_KEY = "31d940b7d80ef62fdd59eb3756c73708";
    private static final String SECRET_KEY = "WWrD5ngL8sl0aqLbasylNBG0fwm15q8rnUgI83oI";
    // HOST CRÍTICO PARA EVITAR o erro 404
    private static final String HOST = "identify-eu-west-1.acrcloud.com";

    private static final int TIMEOUT_MS = 5000;

    public interface RecognitionCallback {
        void onRecognitionSuccess(String title, String artist);
        void onRecognitionFailed(String error);
        void showLoading(boolean isLoading);
    }

    public AcrCloudDelegate(Context context, RecognitionCallback callback) {
        this.callback = callback;
        // Construtor direto sem getInstance
        this.acrCloudClient = new ACRCloudClient();
    }

    public boolean init() {
        ACRCloudConfig config = new ACRCloudConfig();

        config.accessKey = ACCESS_KEY;
        config.accessSecret = SECRET_KEY;
        config.host = HOST;
        config.recorderConfig.rate = 8000;
        config.recorderConfig.channels = 1;

        // CORREÇÃO DO USUÁRIO: O campo correto é 'recMode'
        config.recMode = ACRCloudConfig.ACRCloudRecMode.REC_MODE_REMOTE;
        config.requestOnceTimeoutMS = TIMEOUT_MS; // Correção do usuário

        // CORREÇÃO FINAL PARA O LISTENER: Atribui o listener diretamente ao campo 'config.listener'
        // Esta é a abordagem mais robusta quando setListener/setResultListener falham.
        config.acrcloudListener = this;

        // CORREÇÃO DO USUÁRIO: O método correto é 'initWithConfig'
        isInitialized = acrCloudClient.initWithConfig(config);

        if (isInitialized) {
            // A linha acrCloudClient.setResultListener(this); foi removida.
            Log.d(TAG, "ACRCloud inicializado com sucesso.");
        } else {
            Log.e(TAG, "Falha ao inicializar o ACRCloud. Verifique as chaves e o HOST.");
        }

        return isInitialized;
    }

    public void startRecognize() {
        if (!isInitialized) {
            callback.onRecognitionFailed("Serviço de Reconhecimento não inicializado. Verifique as configurações.");
            return;
        }

        if (!acrCloudClient.startRecognize()) {
            callback.onRecognitionFailed("Falha ao iniciar o processo de gravação/reconhecimento.");
        } else {
            callback.showLoading(true);
            Log.i(TAG, "Reconhecimento iniciado.");
        }
    }

    public void release() {
        if (acrCloudClient != null) {
            acrCloudClient.release();
            acrCloudClient = null;
            isInitialized = false;
            Log.i(TAG, "ACRCloud liberado.");
        }
    }

    // --- MÉTODOS IACRCloudListener ---

    @Override
    public void onResult(ACRCloudResult acrCloudResult) {
        if (acrCloudClient != null) {
            acrCloudClient.cancel();
            callback.showLoading(false);
        }

        String jsonResult = acrCloudResult.getResult();
        Log.d(TAG, "Resultado JSON: " + jsonResult);

        parseResult(jsonResult);
    }

    @Override
    public void onVolumeChanged(double volume) {
        // Nada a fazer, mas o método deve estar implementado
    }
    public void onNotice(String notice) {
        Log.d(TAG, "ACRCloud Notice: " + notice);
    }

    // --- LÓGICA PRINCIPAL DE PARSING ---
    private void parseResult(String jsonResult) {
        String title = "Desconhecido";
        String artist = "Desconhecido";
        boolean success = false;

        try {
            JSONObject json = new JSONObject(jsonResult);
            JSONObject status = json.getJSONObject("status");
            int statusCode = status.getInt("code");

            if (statusCode == 0) {
                // Sucesso na comunicação com a API, agora checa os metadados
                JSONObject metadata = json.getJSONObject("metadata");

                if (metadata.has("music")) {
                    JSONArray musicArray = metadata.getJSONArray("music");
                    if (musicArray.length() > 0) {
                        JSONObject music = musicArray.getJSONObject(0);

                        // Extrai título
                        if (music.has("title")) {
                            title = music.getString("title");
                        }

                        // Extrai artista
                        if (music.has("artists")) {
                            JSONArray artistsArray = music.getJSONArray("artists");
                            if (artistsArray.length() > 0) {
                                artist = artistsArray.getJSONObject(0).getString("name");
                            }
                        }

                        // Marca como sucesso se encontrou pelo menos um título ou artista
                        success = !title.equals("Desconhecido") || !artist.equals("Desconhecido");
                    }
                }
            }

            if (success) {
                callback.onRecognitionSuccess(title, artist);
            } else {
                String errorMsg = status.getString("msg");
                // Se a mensagem for "Success" mas o código 0 e não houver música, significa "No result"
                if (errorMsg.equals("No result") || (statusCode == 0 && !success)) {
                    // Mensagem de erro mais amigável
                    callback.onRecognitionFailed("Música não encontrada. Tente novamente com mais clareza.");
                } else {
                    callback.onRecognitionFailed("Erro de API (" + statusCode + "): " + errorMsg);
                }
            }

        } catch (JSONException e) {
            Log.e(TAG, "Erro ao analisar JSON: " + e.getMessage());
            callback.onRecognitionFailed("Erro interno ao processar o resultado da API.");
        }
    }
}
