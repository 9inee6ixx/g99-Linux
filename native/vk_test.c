#include <stdio.h>
#include <stdlib.h>
#include <vulkan/vulkan.h>
int main(void){
    VkApplicationInfo a = {.sType=VK_STRUCTURE_TYPE_APPLICATION_INFO,.apiVersion=VK_API_VERSION_1_1};
    VkInstanceCreateInfo ci = {.sType=VK_STRUCTURE_TYPE_INSTANCE_CREATE_INFO,.pApplicationInfo=&a};
    VkInstance in; VkResult r = vkCreateInstance(&ci, 0, &in);
    if (r) { printf("vkCreateInstance FAIL %d\n", r); return 1; }
    uint32_t n = 8; VkPhysicalDevice d[8];
    vkEnumeratePhysicalDevices(in, &n, d);
    for (uint32_t i=0;i<n;i++){
        VkPhysicalDeviceProperties p; vkGetPhysicalDeviceProperties(d[i], &p);
        printf("GPU: %s\nVulkan %u.%u.%u | driver 0x%x\n", p.deviceName,
          VK_VERSION_MAJOR(p.apiVersion), VK_VERSION_MINOR(p.apiVersion), VK_VERSION_PATCH(p.apiVersion), p.driverVersion);
        uint32_t e = 0; vkEnumerateDeviceExtensionProperties(d[i], 0, &e, 0);
        VkExtensionProperties *x = malloc(e * sizeof *x);
        vkEnumerateDeviceExtensionProperties(d[i], 0, &e, x);
        printf("%u extensions:\n", e);
        for (uint32_t j=0;j<e;j++) printf("  %s\n", x[j].extensionName);
        free(x);
    }
    return 0;
}
