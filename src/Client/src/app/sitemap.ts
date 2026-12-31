import type { MetadataRoute } from "next";
import { SITE } from "@/content/site";

const PATHS = ["", "/features", "/strict-mode", "/faq", "/help", "/request-unlock-code", "/launch", "/releases", "/privacy", "/terms"];

export default function sitemap(): MetadataRoute.Sitemap {
  return PATHS.map((path) => ({ url: `${SITE.url}${path}` }));
}
