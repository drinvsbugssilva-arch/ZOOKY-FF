#include <jni.h>
#include <string>
#include <sstream>
#include <fstream>
#include <cstdlib>
#include <sys/uio.h>
#include <unistd.h>
#include <dirent.h>
#include <fcntl.h>

static int g_pid = -1;
static int g_memfd = -1;

static std::string lerArquivo(const std::string& path) {
    std::ifstream f(path);
    std::stringstream ss;
    ss << f.rdbuf();
    return ss.str();
}

static int acharPidInterno(const std::string& pacote) {
    DIR* dir = opendir("/proc");
    if (!dir) return -1;
    struct dirent* ent;
    while ((ent = readdir(dir)) != nullptr) {
        if (ent->d_name[0] < '0' || ent->d_name[0] > '9') continue;
        std::string conteudo = lerArquivo(std::string("/proc/") + ent->d_name + "/cmdline");
        if (conteudo.find(pacote) != std::string::npos) {
            int pid = atoi(ent->d_name);
            closedir(dir);
            return pid;
        }
    }
    closedir(dir);
    return -1;
}

static bool abrirMemoria(int pid) {
    if (g_memfd >= 0 && g_pid == pid) return true;
    if (g_memfd >= 0) close(g_memfd);
    std::string path = "/proc/" + std::to_string(pid) + "/mem";
    g_memfd = open(path.c_str(), O_RDWR);
    g_pid = pid;
    return g_memfd >= 0;
}

extern "C" JNIEXPORT jint JNICALL
Java_com_zooky_ffmod_Native_acharPid(JNIEnv* env, jobject, jstring pacote) {
    const char* p = env->GetStringUTFChars(pacote, nullptr);
    int pid = acharPidInterno(p);
    env->ReleaseStringUTFChars(pacote, p);
    return pid;
}

extern "C" JNIEXPORT jlong JNICALL
Java_com_zooky_ffmod_Native_acharBaseLib(JNIEnv* env, jobject, jint pid, jstring nomeLib) {
    const char* nome = env->GetStringUTFChars(nomeLib, nullptr);
    std::string maps = lerArquivo("/proc/" + std::to_string(pid) + "/maps");
    std::string alvo(nome);
    env->ReleaseStringUTFChars(nomeLib, nome);

    std::istringstream iss(maps);
    std::string linha;
    while (std::getline(iss, linha)) {
        if (linha.find(alvo) == std::string::npos) continue;
        size_t dash = linha.find('-');
        if (dash == std::string::npos) continue;
        std::string inicio = linha.substr(0, dash);
        return (jlong)strtoull(inicio.c_str(), nullptr, 16);
    }
    return 0;
}

static bool lerRaw(int pid, uint64_t addr, void* out, size_t len) {
    if (!abrirMemoria(pid)) return false;
    struct iovec local{out, len};
    struct iovec remote{reinterpret_cast<void*>(addr), len};
    ssize_t n = process_vm_readv(pid, &local, 1, &remote, 1, 0);
    return n == (ssize_t)len;
}

extern "C" JNIEXPORT jfloat JNICALL
Java_com_zooky_ffmod_Native_lerFloat(JNIEnv*, jobject, jint pid, jlong addr) {
    float v = 0;
    lerRaw(pid, (uint64_t)addr, &v, sizeof(v));
    return v;
}

extern "C" JNIEXPORT jint JNICALL
Java_com_zooky_ffmod_Native_lerInt(JNIEnv*, jobject, jint pid, jlong addr) {
    int v = 0;
    lerRaw(pid, (uint64_t)addr, &v, sizeof(v));
    return v;
}
