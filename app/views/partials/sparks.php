<?php
/** A few brighter stars for the night sky. @var array $stars  each: [across %, down %, size px, seconds, 'wide' or 'phone'] */
?>
<?php foreach ($stars as [$x, $y, $size, $time, $where]): ?><svg class="px-spark px-spark--<?= $where ?>" viewBox="0 0 24 24" style="--x:<?= $x ?>%;--y:<?= $y ?>%;--s:<?= $size ?>px;--t:<?= $time ?>s;--wait:-<?= $x % 7 ?>s"><path d="M12 0C12.3 9.9 14.1 11.7 24 12 14.1 12.3 12.3 14.1 12 24 11.7 14.1 9.9 12.3 0 12 9.9 11.7 11.7 9.9 12 0Z"/><circle cx="12" cy="12" r="1.7"/></svg><?php endforeach; ?>
