#include <stdio.h>
#include <unistd.h>
#include <pthread.h>
#include <gnu/libc-version.h>
#include <sys/utsname.h>
static void *t(void *p){ *(int*)p = 42; return 0; }
int main(void){
    struct utsname u; uname(&u);
    int v = 0; pthread_t th;
    if (pthread_create(&th, 0, t, &v)) { puts("thread FAIL"); return 2; }
    pthread_join(th, 0);
    printf("OK glibc %s | %s %s | page %ld | cores %ld | thread %d\n",
      gnu_get_libc_version(), u.machine, u.release,
      sysconf(_SC_PAGESIZE), sysconf(_SC_NPROCESSORS_ONLN), v);
    return 0;
}
