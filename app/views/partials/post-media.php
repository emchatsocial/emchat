<?php /** The photos of a post or comment. @var array $post */ ?>
<div class="post__gallery" data-gallery>
  <div class="post__media post__media--<?= count($post['media']) ?>" data-gallery-track>
    <?php foreach ($post['media'] as $mItem): ?>
      <a href="<?= e(media_url($mItem['path'])) ?>" target="_blank" class="post__media-item" data-photo>
        <img src="<?= e(media_url($mItem['path'])) ?>" alt="<?= e($mItem['alt']) ?>" loading="lazy" draggable="false"
             width="<?= (int) $mItem['width'] ?>" height="<?= (int) $mItem['height'] ?>">
      </a>
    <?php endforeach; ?>
  </div>
</div>
