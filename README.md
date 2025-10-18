# **🎵 Music Player MVP (Minha Música)**

Este projeto é um aplicativo Android de reprodução de música desenvolvido seguindo a arquitetura **Model-View-Presenter (MVP)**, garantindo a separação de preocupações e manutenibilidade. O objetivo é fornecer uma experiência de usuário fluida com reprodução contínua em segundo plano e gerenciamento de playlists, agora com a funcionalidade avançada de **Reconhecimento de Música**.

## **🚀 Funcionalidades Implementadas**

O projeto implementa todas as funcionalidades obrigatórias e avançadas do guia:

### **I. Reprodução e Controles de Mídia**

* **Controles Essenciais:** Reproduzir, Pausar, Próxima e Anterior. A lógica é contida no Presenter através de métodos como playSong(), pauseSong(), nextSong() e prevSong().  
* **Engine de Mídia:** Utiliza a classe nativa MediaPlayer (ou ExoPlayer, que é o recomendado pelo Google).  
* **Reprodução em Background:** Utiliza um Service (MusicService) para manter a música tocando mesmo que a Activity seja fechada.  
* **Controles de Notificação:** Inclui MediaSessionCompat e NotificationCompat para controles no painel de notificações.  
* **Controles de Modo:** Implementação da lógica de **Shuffle** (escolha aleatória da próxima música) e **Repeat** (reinicia a mesma música após terminar).  
* **SeekBar em Tempo Real:** Atualização contínua do progresso da SeekBar a cada 1 segundo usando um Handler.

### **II. Reconhecimento de Música (ACRCloud)**

* **Ativação por Menu:** A funcionalidade é iniciada através de um item de menu dedicado (action\_recognize) na tela principal.  
* **Delegação de Lógica:** A complexidade da API e gravação é isolada no AcrCloudDelegate, que implementa a interface IACRCloudListener.  
* **Fluxo de Microfone:** O aplicativo solicita permissão de RECORD\_AUDIO em tempo de execução e inicia a gravação do ambiente para a correspondência de áudio.  
* **Gestão de Reprodução:** A reprodução de música local é **pausada automaticamente** (presenter.pausePlayback()) ao iniciar o processo de reconhecimento para evitar conflitos de áudio.  
* **Parsing Inteligente:** O delegado processa o JSON da API para distinguir entre falha de comunicação (erro 404, corrigido com o HOST correto) e **sucesso na comunicação sem resultado** (música não encontrada), exibindo uma mensagem amigável ao usuário final.

### **III. Gerenciamento de Dados e Persistência**

* **Estrutura de Dados:** Utiliza o Room para criar um banco de dados com tabelas para songs, playlists, e a tabela de ligação playlist\_songs.  
* **Leitura de Mídia Local:** O Repositório busca arquivos de áudio do armazenamento do dispositivo via MediaStore (implementação de leitura local).

### **IV. Melhorias de UI e UX**

* **Interface (View):** A interface (Activity/Fragment) tem um layout semelhante ao exemplo fornecido.  
* **Animação da Capa:** Utiliza ObjectAnimator para fazer a capa do álbum girar durante a reprodução.  
* **Transições Suaves:** Utiliza TransitionManager para transições fluidas entre telas.  
* **Busca de Músicas (Estrutura):** O projeto inclui a estrutura no Presenter para filtrar a lista de músicas e atualizar a RecyclerView em tempo real, suportando uma futura SearchView.

## **🏗️ Estrutura e Arquitetura MVP**

O projeto segue estritamente a arquitetura MVP:

| Camada | Componentes Principais | Responsabilidade |
| :---- | :---- | :---- |
| **Model** | Room (SQLite), Objetos Song/Playlist | Gerenciamento e persistência dos dados. |
| **View** | MainActivity, PlaylistActivity | A interface, responsável por exibir os dados e capturar entradas do usuário. |
| **Presenter** | MusicPlayerPresenter | Mediação entre Model e View, contendo toda a lógica de negócio e controle do player. |
| **Service** | MusicService | Manter a reprodução em background. |
| **Utilitário** | AcrCloudDelegate | Gerenciar a lógica externa (API do ACRCloud) e callbacks de gravação de áudio. |

## **⚙️ Tecnologias Utilizadas**

| Categoria | Tecnologia |
| :---- | :---- |
| **Linguagem** | Java |
| **Arquitetura** | MVP \+ Service \+ Room \+ LiveData |
| **Persistência** | Android Room (SQLite ORM) |
| **Mídia** | MediaPlayer |
| **Reconhecimento** | ACRCloud SDK (acrcloud-universal-sdk-1.3.30.jar) |
| **Assets** | Glide/Picasso (Necessário para capas de álbuns) |

## **🛠️ Instalação e Execução**

### **Pré-requisitos**

* Android Studio.  
* SDK Android com API 34+ (ou a versão mínima definida no build.gradle).  
* O arquivo acrcloud-universal-sdk-1.3.30.jar deve ser adicionado à pasta libs/ do módulo.

### **1\. Clonar o Repositório**

git clone \[https://docs.github.com/pt/repositories\](https://docs.github.com/pt/repositories)  
cd MusicPlayerMVP  
