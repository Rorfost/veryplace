/** The most words that it takes from the page. */
const MAX_WORDS = 1000;

/**
 * The small program behind the button in the bookmarks bar. It runs on the website that the user
 * looks at, only after a click. It reads the address, the title and the marked words, and opens our
 * page with them in a small window. "noopener" means that the website cannot reach that window.
 */
export function toBrowserButton(ourWebsite: string) {
    const program = `(()=>{const s=new URLSearchParams({address:location.href,title:document.title,text:String(getSelection()).slice(0,${MAX_WORDS})});open("${ourWebsite}/incoming#"+s,"_blank","noopener,popup,width=560,height=760")})()`;

    return `javascript:${encodeURIComponent(program)}`;
}
