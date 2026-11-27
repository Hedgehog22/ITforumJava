/**
 * Music cat: plays background music and keeps it going from page to page.
 *
 * Every full page load stops audio, so the player remembers the track, the position and whether it was playing, and continues on the next page.
 */
document.addEventListener('DOMContentLoaded', function () {

    const musicCat = document.getElementById('music-cat');
    if (!musicCat) return;

    const tracks = [
        'audio/track1.mp3',
        'audio/track2.mp3',
        'audio/track3.mp3'
    ];

    // localStorage can be unavailable (private mode, blocked site data)
    const store = {
        get(key) { try { return localStorage.getItem(key); } catch (e) { return null; } },
                          set(key, value) { try { localStorage.setItem(key, String(value)); } catch (e) { /* ignore */ } }
    };

    const audio = new Audio();
    audio.volume = 0.1;
    audio.preload = 'auto';

    // restore: track index (not the URL), position, playing state
    let trackIndex = parseInt(store.get('music-track-index'), 10);
    if (!(trackIndex >= 0 && trackIndex < tracks.length)) trackIndex = 0;
    const savedTime = parseFloat(store.get('music-time')) || 0;
    let wantsToPlay = store.get('music-playing') === 'true';

    function save() {
        store.set('music-track-index', trackIndex);
        store.set('music-time', audio.currentTime || 0);
        store.set('music-playing', wantsToPlay);
    }

    function showState() {
        musicCat.classList.toggle('is-playing', !audio.paused);
    }

    function load(index, time) {
        trackIndex = index;
        audio.src = tracks[index];
        if (time > 0) {
            // the position can only be set once the file's length is known
            audio.addEventListener('loadedmetadata', function seek() {
                audio.removeEventListener('loadedmetadata', seek);
                if (time < audio.duration) audio.currentTime = time;
            });
        }
    }

    function play() {
        return audio.play().then(showState).catch(function () {
            // sound blocked until the visitor interacts with this page
            waitForInteraction();
        });
    }

    function waitForInteraction() {
        const resume = function () {
            document.removeEventListener('pointerdown', resume, true);
            document.removeEventListener('keydown', resume, true);
            if (wantsToPlay && audio.paused) play();
        };
            document.addEventListener('pointerdown', resume, true);
            document.addEventListener('keydown', resume, true);
    }

    load(trackIndex, savedTime);
    if (wantsToPlay) play();

    // click on the cat: play / pause
    musicCat.addEventListener('click', function (e) {
        e.stopPropagation();
        if (audio.paused) {
            wantsToPlay = true;
            play();
        } else {
            wantsToPlay = false;
            audio.pause();
        }
        save();
    });

    // track files are not in the repository (see audio/README.md); without them the cat just stays quiet
    audio.addEventListener('error', function () {
        wantsToPlay = false;
        audio.pause();
        save();
        showState();
        musicCat.title = 'No music files found in audio/';
    });

    audio.addEventListener('play', showState);
    audio.addEventListener('pause', showState);

    // next track when one ends
    audio.addEventListener('ended', function () {
        load((trackIndex + 1) % tracks.length, 0);
        play();
        save();
    });

    // save often, and once more right before leaving the page
    setInterval(function () { if (!audio.paused) save(); }, 1000);
    window.addEventListener('pagehide', save);
});
