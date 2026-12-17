let proxyState = { enabled: false, host: "", port: 0 };

function refreshProxy() {
  browser.runtime.sendNativeMessage("emtiaz_helper", { type: "get_proxy" })
    .then(res => {
      if (res && typeof res.enabled === "boolean") {
        proxyState = res;
      }
    })
    .catch(() => {});
}

refreshProxy();

browser.proxy.onRequest.addListener(
  () => {
    if (proxyState.enabled && proxyState.host && proxyState.port > 0) {
      return { type: "http", host: proxyState.host, port: Number(proxyState.port) };
    }
    return { type: "direct" };
  },
  { urls: ["<all_urls>"] }
);

browser.runtime.onMessage.addListener((msg) => {
  if (msg && msg.type === "get_page_config") {
    refreshProxy();
    return browser.runtime.sendNativeMessage("emtiaz_helper", {
      type: "get_page_config",
      url: msg.url || ""
    });
  }
});
