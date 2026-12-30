<?php
declare(strict_types=1);

namespace App;

/**
 * Image intake: validates, strips metadata (EXIF/GPS) by re-encoding with GD,
 * resizes to a max edge, and writes a web-friendly JPEG/PNG.
 * Privacy-focused: uploaded photos never keep location data.
 */
final class Image
{
    public const ERR_NONE = 0;

    /** Never ask the server for more than this to open one photo (about 75 megapixels). */
    private const MAX_MEMORY = 320 * 1024 * 1024;

    /**
     * @return array{path:string,width:int,height:int}|array{error:string}
     */
    /**
     * @param string $subdir  folder under the media root, e.g. "posts" or "avatars"
     */
    public static function process(array $file, string $subdir, int $maxEdge, ?int $square = null): array
    {
        $subdir = trim($subdir, '/');
        $destDir = rtrim((string) App::config('media_path'), '/') . '/' . $subdir;

        if (($file['error'] ?? UPLOAD_ERR_NO_FILE) !== UPLOAD_ERR_OK) {
            return ['error' => t('Upload failed.')];
        }
        if (!is_uploaded_file($file['tmp_name']) && !is_file($file['tmp_name'])) {
            return ['error' => t('Invalid upload.')];
        }
        $maxBytes = (int) App::config('max_upload_bytes', 8 * 1024 * 1024);
        if (($file['size'] ?? 0) > $maxBytes) {
            return ['error' => t('Image is larger than {0} MB.', [(int) round($maxBytes / 1048576)])];
        }
        if (!function_exists('gd_info')) {
            return ['error' => t('Server is missing the GD image library.')];
        }

        $info = @getimagesize($file['tmp_name']);
        if ($info === false) {
            return ['error' => t('That file is not a valid image.')];
        }
        [$w, $h] = $info;
        $type = $info[2];
        if (!self::makeRoom((int) $w, (int) $h)) {
            return ['error' => t('That photo is too large. Please choose a smaller one.')];
        }

        $src = match ($type) {
            IMAGETYPE_JPEG => @imagecreatefromjpeg($file['tmp_name']),
            IMAGETYPE_PNG  => @imagecreatefrompng($file['tmp_name']),
            IMAGETYPE_GIF  => @imagecreatefromgif($file['tmp_name']),
            IMAGETYPE_WEBP => function_exists('imagecreatefromwebp') ? @imagecreatefromwebp($file['tmp_name']) : null,
            default        => null,
        };
        if (!$src) {
            return ['error' => t('Unsupported image format (use JPEG, PNG, GIF or WebP).')];
        }

        // Square photos use the middle of the picture, read straight from the original (no second full-size copy).
        $sx = $sy = 0;
        if ($square !== null) {
            $side = min($w, $h);
            $sx = (int) (($w - $side) / 2);
            $sy = (int) (($h - $side) / 2);
            $w = $h = $side;
            $maxEdge = $square;
        }

        $scale = min(1, $maxEdge / max($w, $h));
        $nw = max(1, (int) round($w * $scale));
        $nh = max(1, (int) round($h * $scale));

        $dst = imagecreatetruecolor($nw, $nh);
        imagealphablending($dst, false);
        imagesavealpha($dst, true);
        imagecopyresampled($dst, $src, 0, 0, $sx, $sy, $nw, $nh, $w, $h);
        imagedestroy($src);

        $hasAlpha = in_array($type, [IMAGETYPE_PNG, IMAGETYPE_WEBP, IMAGETYPE_GIF], true);
        $ext = $hasAlpha ? 'png' : 'jpg';
        $name = $subdir . '/' . date('Y/m') . '/' . bin2hex(random_bytes(16)) . '.' . $ext;
        $full = rtrim((string) App::config('media_path'), '/') . '/' . $name;
        @mkdir(dirname($full), 0775, true);

        $ok = $hasAlpha ? imagepng($dst, $full, 6) : imagejpeg($dst, $full, 82);
        imagedestroy($dst);

        if (!$ok) {
            return ['error' => t('Could not save the processed image.')];
        }
        return ['path' => $name, 'width' => $nw, 'height' => $nh];
    }

    /**
     * An open photo takes 4 bytes per pixel, so a 48-megapixel phone photo needs
     * more than the usual limit. Ask for enough first: running out halfway can't
     * be caught and would only show the visitor a crash.
     */
    private static function makeRoom(int $w, int $h): bool
    {
        $need = memory_get_usage(true) + $w * $h * 4 + 24 * 1024 * 1024;
        $setting = trim((string) ini_get('memory_limit'));
        $unit = ['k' => 1024, 'm' => 1024 ** 2, 'g' => 1024 ** 3][strtolower(substr($setting, -1))] ?? 1;
        $limit = (int) $setting * $unit;
        if ($limit <= 0 || $need <= $limit) {
            return true;
        }
        return $need <= self::MAX_MEMORY && @ini_set('memory_limit', (string) $need) !== false;
    }
}
