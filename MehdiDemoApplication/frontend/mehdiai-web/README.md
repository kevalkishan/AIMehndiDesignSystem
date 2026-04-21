# MehdiAI Frontend

Modern React + TailwindCSS frontend for AI Mehndi image generation.

## Run

```bash
npm install
npm run dev
```

## Docker

Build:

```bash
docker build -t mehdiai-web .
```

Run:

```bash
docker run --rm -p 80:80 \
  -e API_BASE_URL=https://YOUR_BACKEND_HOST \
  mehdiai-web
```

If the backend is on the same host and exposed separately, set `API_BASE_URL` to that backend URL. If the backend is already behind the same domain, leave it empty and route `/api` there.

Create `.env` from `.env.example` and set:

```bash
VITE_API_BASE_URL=http://localhost:8080
VITE_LOGIN_ENDPOINT=/api/auth/login
VITE_REGISTER_ENDPOINT=/api/auth/register
VITE_CUSTOM_PAYMENT_QR_IMAGE_URL=
VITE_CUSTOM_PAYMENT_QR_VALUE=https://razorpay.me/@kevalkishan
```

## Included Screens

- Landing page with hero, upload, generate button
- Guest generation flow with payment QR confirmation modal
- Login and Register pages
- Logged-in dashboard with generator, gallery, and subscription access
- Subscription page with live plan list and payment confirmation

## Reusable Components

- `Navbar`
- `ImageUploader`
- `ImagePreview`
- `Gallery`
- `GalleryCard`
- `SubscriptionPlans`
- `QRCodeModal`
- `PaymentQrModal`
