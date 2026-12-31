import type { MetadataRoute } from "next";
import { SITE } from "@/content/site";

const PATHS = ["", "/features", "/strict-mode", "/faq", "/help", "/launch", "/releases", "/privacy", "/terms"];

export default function sitemap(): MetadataRoute.Sitemap {
  return PATHS.map((path) => ({ url: `${SITE.url}${path}` }));
}
