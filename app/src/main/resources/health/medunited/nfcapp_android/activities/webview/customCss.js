if (document.readyState === "loading") {
  // Loading hasn't finished yet
  document.addEventListener("DOMContentLoaded", injectCustomCSS);
} else {
  // `DOMContentLoaded` has already fired
  injectCustomCSS();
}

function injectCustomCSS(event) {
    const parent = document.getElementsByTagName('head').item(0);
    const style = document.createElement('style');
    style.type = 'text/css';
    // Tell the browser to BASE64-decode the string into your script !!!
    style.innerHTML = window.atob('%{encodedCSS}');
    parent.appendChild(style);
}
