(function () {
  browser.runtime.sendMessage({ type: "get_page_config", url: location.href })
    .then(res => {
      if (!res) return;
      if (res.zoom && res.zoom > 0 && res.zoom < 1.0) {
        try {
          document.documentElement.style.zoom = String(res.zoom);
        } catch (e) {}
      }
      if (Array.isArray(res.scripts)) {
        res.scripts.forEach(code => {
          try {
            const fn = new Function(code);
            fn();
          } catch (e) {}
        });
      }
    })
    .catch(() => {});
})();
