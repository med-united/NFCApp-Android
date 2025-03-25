// set cookie consent to minimum required
document.cookie = "ENABLE_TRACKERS_COMFORT=false; expires=Session; path=/";
document.cookie = "ENABLE_TRACKERS=false; expires=Session; path=/";
document.cookie = "cookieAgreement=false; expires=Tue, 01 Apr 2030 12:00:00 GMT; path=/";

if (document.readyState === "loading") {
  // Loading hasn't finished yet
  document.addEventListener("DOMContentLoaded", injectKronsoftEncryptJS);
} else {
  // `DOMContentLoaded` has already fired
  injectKronsoftEncryptJS(event);
}

function injectKronsoftEncryptJS(event) {
    var parentTag = document.getElementsByTagName('head').item(0);
    var scriptTag = document.createElement('script');
    scriptTag.type = 'text/javascript';
    scriptTag.src = '/ecommerce/images/js/KronsoftEncryptor.min.js'
    scriptTag.onload = addToBasket;
    parentTag.appendChild(scriptTag);
}

function addToBasket() {
    const publicKey = 'MIGfMA0GCSqGSIb3DQEBAQUAA4GNADCBiQKBgQCSdl3rcMINmWdMpExRMVi8y3WsDmO3OUk1gCjtkCB3CDuCS8ImTWLaMyqz/6aaC7Ujs+lsCnUFHCMgWb37HF2QTFDabT1JC+NXSK0K/DNM9L8D9dFZuvcgDPwgY8WHvAM/0jCfRBqMOMsAtgRo1bJnTCDT+I+/zq9Mf6QjRgqyKQIDAQAB';
    const shopBaseUrl = '%{shopBaseUrl}'; // this must be replaced before using

    // define the hashing
    const hashValue = val =>
      crypto.subtle
        .digest('SHA-256', new TextEncoder('utf-8').encode(val))
        .then(h => {
          let hexes = [],
            view = new DataView(h);
          for (let i = 0; i < view.byteLength; i += 4)
            hexes.push(('00000000' + view.getUint32(i).toString(16)).slice(-8));
          return hexes.join('');
        });

    // define the fetching
    async function addToCartBarcodeProduct(encryptedString, hash) {
        return fetch(shopBaseUrl + "/addToCartBarcodeProduct", {
          "headers": {
            "accept": "/",
            "accept-language": "de,en;q=0.9",
            "content-type": "application/x-www-form-urlencoded; charset=UTF-8",
            "x-requested-with": "XMLHttpRequest"
          },
          "body": "encryptedString=" + encryptedString + "&hash=" + hash,
          "method": "POST",
          "mode": "cors",
          "credentials": "include"
        }).then((response) => {
            if (response.ok) {
                response.text().then((text) => {
                    if (text == 'success') {
                        Android.showToast('Success. (encryptedString:' + encryptedString + ', hash: ' + hash + ')');
                        console.log('Success. (encryptedString:' + encryptedString + ', hash: ' + hash + ')')
                    } else if (text == 'success_already_added') {
                        Android.showToast('Already added. (encryptedString:' + encryptedString + ', hash: ' + hash + ')');
                        console.log('Already added. (encryptedString:' + encryptedString + ', hash: ' + hash + ')')
                    } else {
                        Android.showToast('Something went wrong. (encryptedString:' + encryptedString + ', hash: ' + hash + ')');
                        console.log('Something went wrong. (encryptedString:' + encryptedString + ', hash: ' + hash + ')')
                        throw new Error(`Response text: ` + text);
                    }
                });
            } else {
              // Android.showToast('Something went wrong. (encryptedString:${encryptedString}, hash:${hash})');
              throw new Error(`Response status: ` + response.status);
            }
            return true;
        });
    };

    async function processTasks() {
        const promises = [];
        %{prescriptionUrls}.forEach(prescriptionUrl => {
            // do the encryption
            const stringToEncrypt = JSON.stringify({urls:[prescriptionUrl]});
            const encryptedString = KronsoftEncryptor.encrypt(publicKey, stringToEncrypt);
            promises.push(hashValue(prescriptionUrl).then((hash) => {
                return addToCartBarcodeProduct(encryptedString, hash);
            }));
        });
        return promises;
    };

    processTasks().then((promises) => Promise.all(promises).then((promises) => {
        console.log('DONE ' + promises.length)
        window.location.assign('%{shopReloadUrl}');
    })).catch((error) => {
        Android.showToast('ERROR ' + error);
        console.log('ERROR ' + error);
    });

}