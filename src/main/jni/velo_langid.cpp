// Velo: recognises the language of a message on the phone, with fastText (MIT, in fasttext/)
// and its lid.176 model (CC BY-SA 3.0). Nothing leaves the phone. Used by VeloLangId.java to pick
// the direction of the offline translation.
#include <jni.h>

#include <memory>
#include <mutex>
#include <sstream>
#include <string>
#include <utility>
#include <vector>

#include "fasttext/fasttext.h"

namespace {
std::mutex lock;
std::unique_ptr<fasttext::FastText> model;
}  // namespace

extern "C" JNIEXPORT jboolean JNICALL
Java_eu_siacs_conversations_velo_VeloLangId_nativeLoad(JNIEnv* env, jclass, jstring path) {
    std::lock_guard<std::mutex> guard(lock);
    if (model) {
        return JNI_TRUE;
    }
    const char* chars = env->GetStringUTFChars(path, nullptr);
    const std::string file(chars);
    env->ReleaseStringUTFChars(path, chars);
    try {
        std::unique_ptr<fasttext::FastText> loaded(new fasttext::FastText());
        loaded->loadModel(file);
        model = std::move(loaded);
        return JNI_TRUE;
    } catch (...) {
        return JNI_FALSE;
    }
}

// "it 0.97" for the most likely language, or "" when there is no model or no answer.
extern "C" JNIEXPORT jstring JNICALL
Java_eu_siacs_conversations_velo_VeloLangId_nativeDetect(JNIEnv* env, jclass, jstring text) {
    std::lock_guard<std::mutex> guard(lock);
    if (!model) {
        return env->NewStringUTF("");
    }
    const char* chars = env->GetStringUTFChars(text, nullptr);
    std::string line(chars);
    env->ReleaseStringUTFChars(text, chars);
    for (char& c : line) {
        if (c == '\n' || c == '\r') {
            c = ' ';
        }
    }
    line.push_back('\n');
    try {
        std::istringstream in(line);
        std::vector<std::pair<fasttext::real, std::string>> predictions;
        model->predictLine(in, predictions, 1, 0.0);
        if (predictions.empty()) {
            return env->NewStringUTF("");
        }
        std::string label = predictions[0].second;
        const std::string prefix = "__label__";
        if (label.compare(0, prefix.size(), prefix) == 0) {
            label = label.substr(prefix.size());
        }
        std::ostringstream out;
        out << label << ' ' << predictions[0].first;
        return env->NewStringUTF(out.str().c_str());
    } catch (...) {
        return env->NewStringUTF("");
    }
}
