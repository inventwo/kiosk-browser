// =====================================================================
// VIS-inventwo-Kiosk Setup
// Legt die Datenpunkte unter 0_userdata.0.VIS-inventwo-Kiosk an und füllt Defaults.
// Die VIS-URL wird aus web sowie vis-2 bzw. vis ermittelt.
// Vorhandene Werte bleiben erhalten, damit z. B. eine Projekt-URL nicht
// überschrieben wird. Alte Datenpunkte unter 0_userdata.0.VIS-Kiosk werden
// übernommen, falls die neuen noch leer sind.
// =====================================================================

const CHANNEL = '0_userdata.0.VIS-inventwo-Kiosk';
const LEGACY_CHANNEL = '0_userdata.0.VIS-Kiosk';
const URL_ID = CHANNEL + '.url';
const TIMEOUT_ID = CHANNEL + '.screensaverTimeout';
const HINT_ID = CHANNEL + '.hint';
const HINT_COLOR_ID = CHANNEL + '.hintColor';
const HOST_ID = CHANNEL + '.host';
const API_PORT_ID = CHANNEL + '.apiPort';

// Leer lassen, dann versucht das Skript die LAN-IP selbst zu finden.
const HOST_OVERRIDE = '';
const DEFAULT_TIMEOUT = 120;
const DEFAULT_HINT_COLOR = '#FFFFFF';

async function main() {
    const web = await findEnabledInstance('web');
    if (!web) {
        log('VIS-inventwo-Kiosk: Keine aktive web-Instanz gefunden.', 'error');
        return;
    }

    const api = await findEnabledInstance('simple-api');
    if (!api) {
        log('VIS-inventwo-Kiosk: simple-api fehlt. Bitte den Adapter installieren und starten.', 'error');
        return;
    }

    const webNative = web.native || {};
    const apiNative = api.native || {};
    const host = HOST_OVERRIDE || hostFromBind(webNative.bind) || detectLanIp();
    if (!host) {
        log('VIS-inventwo-Kiosk: Keine LAN-IP gefunden. HOST_OVERRIDE im Skript setzen.', 'warn');
        return;
    }

    const webPort = Number(webNative.port || 8082);
    const webSecure = isTrue(webNative.secure);
    const protocol = webSecure ? 'https' : 'http';
    const visPath = await detectVisPath();
    const visUrl = protocol + '://' + host + ':' + webPort + visPath;
    const apiInfo = await resolveApi(apiNative, webPort, webSecure);

    await ensureChannel();
    await ensureState(URL_ID, visUrl, {
        name: 'VIS-Adresse',
        type: 'string',
        role: 'url',
        desc: 'Adresse, die das Wandtablet laden soll'
    });
    await ensureState(TIMEOUT_ID, DEFAULT_TIMEOUT, {
        name: 'Screensaver nach Sekunden',
        type: 'number',
        role: 'level',
        unit: 's',
        min: 10,
        max: 3600,
        desc: 'Wartezeit ohne Berührung, bis der Screensaver startet'
    });
    await ensureState(HINT_ID, '', {
        name: 'Hinweis im Screensaver',
        type: 'string',
        role: 'text',
        desc: 'Optionaler Hinweistext unter Uhrzeit und Datum'
    });
    await ensureState(HINT_COLOR_ID, DEFAULT_HINT_COLOR, {
        name: 'Farbe Hinweistext',
        type: 'string',
        role: 'level.color.rgb',
        desc: 'HEX-Farbe für den Hinweistext, z. B. #FFFFFF oder #FF0000'
    });
    await ensureState(HOST_ID, host, {
        name: 'ioBroker-Host',
        type: 'string',
        role: 'text',
        desc: 'LAN-Adresse des ioBroker für das Tablet'
    }, true);
    await ensureState(API_PORT_ID, apiInfo.port, {
        name: 'Simple-API Port',
        type: 'number',
        role: 'value.port',
        desc: 'Port der Simple-API'
    }, true);
    await migrateLegacy({
        url: visUrl,
        screensaverTimeout: DEFAULT_TIMEOUT,
        hint: '',
        hintColor: DEFAULT_HINT_COLOR,
        host: host,
        apiPort: apiInfo.port
    });

    if (isTrue(webNative.auth)) {
        log('VIS-inventwo-Kiosk: web hat Authentifizierung aktiv. Die Tablet-App erwartet aktuell VIS ohne Login.', 'warn');
    }
    if (apiInfo.auth) {
        log('VIS-inventwo-Kiosk: simple-api hat Authentifizierung aktiv. Die Tablet-App erwartet aktuell einen Zugriff ohne Login.', 'warn');
    }
    if (apiInfo.secure) {
        log('VIS-inventwo-Kiosk: simple-api läuft mit HTTPS. Die Tablet-App spricht die Simple-API aktuell per HTTP an.', 'warn');
    }

    log('VIS-inventwo-Kiosk bereit. URL=' + visUrl + '  API=' + host + ':' + apiInfo.port);
    log('Am Tablet beim ersten Start ' + host + ' und Port ' + apiInfo.port + ' eintragen.');
    log('Die Projekt-URL kann danach im Datenpunkt ' + URL_ID + ' angepasst werden.');
}

async function migrateLegacy(defaults) {
    const names = ['url', 'screensaverTimeout', 'hint', 'hintColor', 'host', 'apiPort'];
    for (const name of names) {
        const fromId = LEGACY_CHANNEL + '.' + name;
        const toId = CHANNEL + '.' + name;
        if (!(await objectExists(fromId)) || !(await objectExists(toId))) {
            continue;
        }
        const legacy = await getStateAsync(fromId);
        if (!legacy || legacy.val === null || legacy.val === undefined || legacy.val === '') {
            continue;
        }
        const current = await getStateAsync(toId);
        const empty = !current || current.val === null || current.val === undefined || current.val === '';
        const stillDefault = current && String(current.val) === String(defaults[name]);
        if (empty || stillDefault) {
            await setStateAsync(toId, legacy.val, true);
            log('VIS-inventwo-Kiosk: ' + fromId + ' nach ' + toId + ' übernommen.');
        }
    }
}

async function detectVisPath() {
    if (await findEnabledInstance('vis-2')) {
        return '/vis-2/';
    }
    if (await findEnabledInstance('vis')) {
        return '/vis/';
    }
    log('VIS-inventwo-Kiosk: weder vis-2 noch vis aktiv, verwende /vis-2/', 'warn');
    return '/vis-2/';
}

async function findEnabledInstance(adapter) {
    for (let i = 0; i < 10; i++) {
        const id = 'system.adapter.' + adapter + '.' + i;
        if (!(await objectExists(id))) {
            continue;
        }
        const obj = getObject(id);
        if (obj && obj.common && obj.common.enabled) {
            return obj;
        }
    }
    return null;
}

async function resolveApi(apiNative, webPort, webSecure) {
    const webInstance = apiNative.webInstance;
    if (webInstance) {
        const webId = webInstance.indexOf('system.adapter.') === 0 ? webInstance : 'system.adapter.' + webInstance;
        const web = (await objectExists(webId)) ? getObject(webId) : null;
        const native = web && web.native ? web.native : {};
        return {
            port: Number(native.port || webPort),
            auth: isTrue(native.auth),
            secure: isTrue(native.secure) || webSecure
        };
    }
    return {
        port: Number(apiNative.port || 8087),
        auth: isTrue(apiNative.auth),
        secure: isTrue(apiNative.secure)
    };
}

function hostFromBind(bind) {
    if (!bind || bind === '0.0.0.0' || bind === '::' || bind === '::0') {
        return '';
    }
    return String(bind);
}

function detectLanIp() {
    try {
        const os = require('os');
        const nets = os.networkInterfaces();
        const found = [];
        Object.keys(nets).forEach(name => {
            (nets[name] || []).forEach(info => {
                const family = info.family === 4 || info.family === 'IPv4';
                if (family && !info.internal && info.address) {
                    found.push(info.address);
                }
            });
        });
        const preferred = found.find(ip => ip.startsWith('192.168.') || ip.startsWith('10.') || /^172\.(1[6-9]|2\d|3[0-1])\./.test(ip));
        return preferred || found[0] || '';
    } catch (e) {
        log('VIS-inventwo-Kiosk: LAN-IP konnte nicht gelesen werden: ' + e, 'warn');
        return '';
    }
}

function isTrue(value) {
    return value === true || value === 'true' || value === 1 || value === '1';
}

function objectExists(id) {
    return new Promise(resolve => {
        existsObject(id, (err, isExists) => resolve(!err && isExists === true));
    });
}

async function ensureChannel() {
    if (!(await objectExists(CHANNEL))) {
        await setObjectAsync(CHANNEL, {
            type: 'channel',
            common: { name: 'VIS-inventwo-Kiosk' },
            native: {}
        });
    }
}

async function ensureState(id, value, common, overwrite) {
    const fullCommon = Object.assign({
        read: true,
        write: true,
        def: value
    }, common);

    if (!(await objectExists(id))) {
        await createStateAsync(id, value, false, fullCommon);
        return;
    }

    const state = await getStateAsync(id);
    const empty = !state || state.val === null || state.val === undefined || state.val === '';
    if (overwrite || empty) {
        await setStateAsync(id, value, true);
    }
}

main().catch(err => log('VIS-inventwo-Kiosk Setup Fehler: ' + err, 'error'));
