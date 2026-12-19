import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Camera, CameraResultType, CameraSource, Photo } from '@capacitor/camera';
import { Capacitor } from '@capacitor/core';
import { AuthService } from './auth.service';
import { API_BASE_URL } from '../config';

export interface UploadResult {
  id: string;
  url: string;
  fileName: string;
  sizeBytes: number;
}

/**
 * Service d'upload de photos : caméra via Capacitor (mobile),
 * fallback <input type="file"> sur le web. Le fichier est envoyé
 * au backend (/api/v1/files) qui le stocke sous ./uploads et
 * retourne une URL.
 */
@Injectable({ providedIn: 'root' })
export class PhotoUploadService {
  private readonly apiBase = API_BASE_URL;

  constructor(private readonly http: HttpClient, private readonly auth: AuthService) {}

  /** Renvoie l'URL complète d'un fichier servi par le backend. */
  fullFileUrl(path: string | null | undefined): string | null {
    if (!path) return null;
    return path.startsWith('http') ? path : `${this.apiBase}${path}`;
  }

  /**
   * Ouvre la caméra/galerie sur mobile, sinon un sélecteur de fichiers.
   * Retourne null si l'utilisateur annule.
   */
  async pickImage(source?: 'camera' | 'gallery'): Promise<{ dataUrl?: string } | null> {
    if (!Capacitor.isNativePlatform()) {
      return this.pickImageFromInput();
    }
    try {
      const photo: Photo = await Camera.getPhoto({
        quality: 70,
        height: 1280,
        source: source === 'gallery' ? CameraSource.Photos : CameraSource.Camera,
        resultType: CameraResultType.DataUrl,
        correctOrientation: true,
        saveToGallery: false
      });
      if (!photo.dataUrl) return null;
      return { dataUrl: photo.dataUrl };
    } catch {
      // Plugin indisponible ou annulé → bascule sélecteur web
      return this.pickImageFromInput();
    }
  }

  /** Upload vers le backend (multipart, JWT en header). */
  upload(
    image: { dataUrl?: string },
    entityType: string,
    entityId?: string,
    fileName?: string
  ): Promise<UploadResult> {
    return new Promise((resolve, reject) => {
      if (!image.dataUrl) {
        reject(new Error('Aucune image fournie'));
        return;
      }
      const form = new FormData();
      dataUrlToBlob(image.dataUrl)
        .then((blob) => {
          form.append('file', blob, fileName ?? `photo-${Date.now()}.jpg`);
          form.append('entityType', entityType);
          if (entityId) form.append('entityId', entityId);
          if (fileName) form.append('fileName', fileName);
          const headers = { Authorization: `Bearer ${this.auth.getAccessToken()}` };
          this.http.post<UploadResult>(`${this.apiBase}/files`, form, { headers }).subscribe({
            next: resolve,
            error: (err) => reject(new Error(err?.error?.message ?? 'Échec de l’upload de la photo'))
          });
        })
        .catch(reject);
    });
  }

  /** Fallback web : input file masqué. */
  private pickImageFromInput(): Promise<{ dataUrl?: string } | null> {
    return new Promise((resolve) => {
      const input = document.createElement('input');
      input.type = 'file';
      input.accept = 'image/jpeg,image/png,image/webp';
      input.onchange = () => {
        const file = input.files?.[0];
        if (!file) return resolve(null);
        const reader = new FileReader();
        reader.onload = () => resolve({ dataUrl: reader.result as string });
        reader.onerror = () => resolve(null);
        reader.readAsDataURL(file);
      };
      input.click();
    });
  }
}

function dataUrlToBlob(dataUrl: string): Promise<Blob> {
  return new Promise((resolve, reject) => {
    const [meta, b64] = dataUrl.split(',');
    const mime = meta.match(/data:(.*?);/)?.[1] ?? 'image/jpeg';
    const bin = atob(b64);
    const bytes = new Uint8Array(bin.length);
    for (let i = 0; i < bin.length; i++) bytes[i] = bin.charCodeAt(i);
    resolve(new Blob([bytes], { type: mime }));
  });
}
