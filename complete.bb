#!/usr/bin/env bb

(require '[babashka.http-client :as http]
         '[cheshire.core :as json]
         '[clojure.edn :as edn]
         '[clojure.java.io :as io]
         '[clojure.tools.cli :refer [parse-opts]])

(def config-path
  (-> (io/file *file*)
      (.getParentFile)
      (io/file "resources/config.edn")))

(defn load-config []
  (edn/read-string (slurp config-path)))

(defn post-json [url body]
  (let [resp (http/post url {:headers {"Content-Type" "application/json"}
                             :body (json/generate-string body)})]
    (when-not (= 200 (:status resp))
      (throw (ex-info (str "HTTP " (:status resp)) {:response resp})))
    (json/parse-string (:body resp) true)))

(defn tokenize-by-char [base-url text]
  (mapcat (fn [ch]
            (-> (post-json (str base-url "/tokenize") {:content (str ch)})
                :tokens))
          text))

(def cli-opts
  [["-c" "--char-tokens" "Tokenize prompt character-by-character"]
   ["-n" "--max-tokens N" "Maximum tokens to generate" :parse-fn #(Integer/parseInt %)]
   ["-h" "--help"]])

(let [{:keys [options arguments errors summary]} (parse-opts *command-line-args* cli-opts)
      prompt (first arguments)]
  (when (or (:help options) errors (nil? prompt))
    (when errors (println (clojure.string/join "\n" errors)))
    (println "Usage: complete.bb [options] <prompt>")
    (println summary)
    (System/exit (if errors 1 0)))

  (let [config   (load-config)
        base-url (-> config :llama-server-url (clojure.string/replace #"/$" ""))
        max-tokens (or (:max-tokens options) 30)
        payload  (if (:char-tokens options)
                   (let [token-ids (vec (tokenize-by-char base-url prompt))]
                     (println (str "Token IDs (" (count token-ids) "): " token-ids))
                     {:prompt token-ids :max_tokens max-tokens})
                   {:prompt prompt :max_tokens max-tokens})
        data     (post-json (str base-url "/v1/completions") payload)]
    (print (str (get-in data [:choices 0 :text]) "\n"))))
