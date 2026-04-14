# 🚀 Projeto DRZ - Fullstack + IA

Aplicação fullstack desenvolvida em Java (backend) e HTML/JavaScript (frontend), com integração a uma LLM via API (Groq) para responder perguntas com base em um texto fornecido pelo usuário.

---

## 🧠 Objetivo

Permitir que o usuário:

1. Envie um texto base
2. Faça perguntas sobre esse texto
3. Receba respostas geradas por IA com base apenas no conteúdo fornecido

---

## 🏗️ Arquitetura

### Backend (Java 17)
- HttpServer nativo (sem framework)
- Endpoints REST:
  - `POST /upload-text` → armazena texto
  - `POST /ask` → envia pergunta + contexto para IA

### Frontend
- HTML + JavaScript puro
- Comunicação via `fetch`

---

## 🤖 Integração com IA

A aplicação utiliza uma LLM via API (Groq).

🔗 Documentação oficial:
https://console.groq.com/docs

### Como funciona:
- O texto enviado pelo usuário é armazenado
- Ao fazer uma pergunta, o backend constrói um prompt com:
  - Texto base
  - Pergunta
  - Instrução para responder apenas com base no contexto

👉 Isso simula um modelo de **RAG (Retrieval-Augmented Generation)**

---

## 🔑 Configuração da API (IMPORTANTE)

Para executar o projeto, você precisa de uma API Key da Groq.

### Passos:

1. Acesse:
   https://console.groq.com/

2. Crie uma conta

3. Gere uma API Key

4. No arquivo `Main.java`, substitua:

```java
con.setRequestProperty("Authorization", "Bearer SUA_API_KEY");