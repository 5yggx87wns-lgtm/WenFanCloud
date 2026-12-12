import http from '@ohos.net.http';
import socket from '@ohos.net.socket';
import fileIo from '@ohos.file.fs';
import util from '@ohos.util';

export const UDP_PORT: number = 47823;
export const MAGIC: string = 'WENFANCLOUD_DISCOVER';

export function base(ip: string, port: number): string {
  return `http://${ip}:${port}`;
}

export async function ping(ip: string, port: number): Promise<boolean> {
  const req = http.createHttp();
  try {
    const resp = await req.request(`http://${ip}:${port}/api/ping`, {
      method: http.RequestMethod.GET,
      connectTimeout: 4000,
      readTimeout: 4000
    });
    return resp.responseCode === 200;
  } catch (e) {
    return false;
  } finally {
    req.destroy();
  }
}

export async function upload(baseUrl: string, dev: string, cat: string, path: string,
                             mtime: number, rawPath: string): Promise<number> {
  let file = fileIo.openSync(rawPath, fileIo.OpenMode.READ_ONLY);
  const size = fileIo.statSync(file.fd).size;
  const buf = new ArrayBuffer(size);
  fileIo.readSync(file.fd, buf);
  fileIo.closeSync(file);

  const url = `${baseUrl}/api/upload?dev=${encodeURIComponent(dev)}&cat=${cat}` +
    `&path=${encodeURIComponent(path)}&mtime=${mtime}`;
  const req = http.createHttp();
  try {
    const resp = await req.request(url, {
      method: http.RequestMethod.PUT,
      header: { 'Content-Type': 'application/octet-stream' },
      extraData: buf,
      connectTimeout: 8000,
      readTimeout: 180000
    });
    return resp.responseCode;
  } finally {
    req.destroy();
  }
}

export async function discover(): Promise<string[]> {
  const udp = socket.constructUDPSocketInstance();
  return new Promise<string[]>((resolve) => {
    let done = false;
    const finish = (v: string[]) => {
      if (done) return;
      done = true;
      try { udp.close(); } catch (e) {}
      resolve(v);
    };
    udp.on('message', (value: socket.SocketMessageInfo) => {
      try {
        const text = new util.TextDecoder('utf-8').decodeWithStream(new Uint8Array(value.message));
        const mi = text.match(/"ip"\s*:\s*"?([^",}]+)/);
        const mp = text.match(/"port"\s*:\s*(\d+)/);
        if (mi && mp) finish([mi[1].trim(), mp[1]]);
      } catch (e) {}
    });
    udp.bind({ address: '0.0.0.0', port: 0, family: 1 })
      .then(() => udp.setExtraOptions({ broadcast: true }))
      .then(() => udp.send({ data: MAGIC, address: '255.255.255.255', port: UDP_PORT }))
      .catch(() => finish([]));
    setTimeout(() => finish([]), 3000);
  });
}